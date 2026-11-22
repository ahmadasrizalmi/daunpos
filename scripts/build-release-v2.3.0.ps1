# Build and verify DaunPOS 2.3.0 using the existing 2.2.0 signing identity.
# Passwords are entered locally through secure PowerShell prompts and are never written to disk.
$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$keystorePath = Join-Path $projectRoot "keystore\daunpos-release.jks"
$baselineApk = Join-Path $projectRoot "release\daunpos-v2.2.0-release.apk"
$builtApk = Join-Path $projectRoot "app\build\outputs\apk\release\app-release.apk"
$targetApk = Join-Path $projectRoot "release\verified\daunpos-v2.3.0-release.apk"
$expectedPackage = "com.daunpos.app"
$expectedVersionCode = "12"
$expectedVersionName = "2.3.0"
$keyAlias = "daunpos"

# Windows PowerShell can turn harmless stderr messages from Java tools
# (for example, the _JAVA_OPTIONS banner) into terminating errors when
# ErrorActionPreference is Stop. Capture native output safely and inspect
# the real process exit code instead.
function Invoke-NativeCommand([scriptblock]$Command) {
    $previousPreference = $ErrorActionPreference
    try {
        $ErrorActionPreference = "Continue"
        $nativeOutput = @(& $Command 2>&1)
        $nativeExitCode = $LASTEXITCODE
    }
    finally {
        $ErrorActionPreference = $previousPreference
    }
    $outputText = @($nativeOutput | ForEach-Object { $_.ToString() })
    return [pscustomobject]@{
        ExitCode = $nativeExitCode
        Output = $outputText
    }
}

function Get-CertificateSha256([string]$ApkPath, [string]$ApkSignerPath) {
    $result = Invoke-NativeCommand { & $ApkSignerPath verify --print-certs $ApkPath }
    if ($result.ExitCode -ne 0) {
        throw ("APK signature verification failed: " + $ApkPath + " " + ($result.Output -join " "))
    }
    $line = $result.Output | Select-String "Signer #1 certificate SHA-256 digest"
    if (-not $line) {
        throw ("Could not read signer SHA-256 fingerprint. Tool output: " + ($result.Output -join " "))
    }
    return (($line.Line -split ":", 2)[1]).Trim().ToLowerInvariant()
}

function Convert-SecureStringToPlainText([Security.SecureString]$Value) {
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Value)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer)
    }
    finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
    }
}

if (-not (Test-Path $keystorePath)) { throw "Existing release keystore is missing." }
if (-not (Test-Path $baselineApk)) { throw "Baseline release 2.2.0 is missing." }
if (Test-Path $targetApk) { throw "Target already exists; it will not be overwritten." }

$sdkCandidates = @()
if ($env:ANDROID_SDK_ROOT) { $sdkCandidates += $env:ANDROID_SDK_ROOT }
if ($env:ANDROID_HOME) { $sdkCandidates += $env:ANDROID_HOME }
$sdkCandidates += "C:\Android\Sdk"
$sdkCandidates += (Join-Path $env:LOCALAPPDATA "Android\Sdk")

$apksigner = $null
$aapt = $null
foreach ($sdk in ($sdkCandidates | Select-Object -Unique)) {
    $buildTools = Join-Path $sdk "build-tools\36.0.0"
    $candidateSigner = Join-Path $buildTools "apksigner.bat"
    $candidateAapt = Join-Path $buildTools "aapt.exe"
    if ((Test-Path $candidateSigner) -and (Test-Path $candidateAapt)) {
        $apksigner = $candidateSigner
        $aapt = $candidateAapt
        break
    }
}
if (-not $apksigner) { throw "Android SDK build-tools 36.0.0 with apksigner/aapt were not found." }

$baselineFingerprint = Get-CertificateSha256 $baselineApk $apksigner
Write-Host "DaunPOS 2.3.0 release signing"
Write-Host "Baseline certificate: $baselineFingerprint"
Write-Host "The existing keystore will be used. No new signing key will be created."
Write-Host ""

$storeSecure = $null
$keySecure = $null
$storePlain = $null
$keyPlain = $null
$originalJavaOptions = $env:_JAVA_OPTIONS
# Keep _JAVA_OPTIONS: TieredStopAtLevel=1 is required to avoid the observed HotSpot C2 JVM crash.
Push-Location $projectRoot
try {
    $storeSecure = Read-Host "Enter existing keystore password (input hidden)" -AsSecureString
    $keySecure = Read-Host "Enter existing key password for alias 'daunpos' (input hidden)" -AsSecureString
    if ($storeSecure.Length -eq 0 -or $keySecure.Length -eq 0) {
        throw "Signing passwords cannot be empty."
    }

    $storePlain = Convert-SecureStringToPlainText $storeSecure
    $keyPlain = Convert-SecureStringToPlainText $keySecure
    $env:DAUNPOS_STORE_PASSWORD = $storePlain
    $env:DAUNPOS_KEY_ALIAS = $keyAlias
    $env:DAUNPOS_KEY_PASSWORD = $keyPlain

    Write-Host ""
    Write-Host "Building signed release APK..."
    $buildLogDirectory = Join-Path $projectRoot "build\logs"
    New-Item -ItemType Directory -Path $buildLogDirectory -Force | Out-Null
    $buildLog = Join-Path $buildLogDirectory "release-v2.3.0-gradle.log"
    $buildResult = Invoke-NativeCommand { & .\gradlew.bat assembleRelease --no-daemon --console=plain --stacktrace }
    $buildResult.Output | Set-Content -Path $buildLog -Encoding UTF8
    $buildResult.Output | ForEach-Object { Write-Host $_ }
    if ($buildResult.ExitCode -ne 0) {
        Write-Host ""
        Write-Host "Gradle diagnostic log: $buildLog" -ForegroundColor Yellow
        Write-Host "Last 100 lines of Gradle output:" -ForegroundColor Yellow
        $buildResult.Output | Select-Object -Last 100 | ForEach-Object { Write-Host $_ }
        throw ("Gradle assembleRelease failed with exit code " + $buildResult.ExitCode)
    }
    if (-not (Test-Path $builtApk)) { throw "Gradle did not produce app-release.apk." }

    $actualFingerprint = Get-CertificateSha256 $builtApk $apksigner
    if ($actualFingerprint -ne $baselineFingerprint) {
        throw "Signing certificate mismatch. APK was NOT copied to release folder."
    }

    $badgingResult = Invoke-NativeCommand { & $aapt dump badging $builtApk }
    if ($badgingResult.ExitCode -ne 0) { throw "Could not inspect APK package metadata." }
    $packageLine = ($badgingResult.Output | Select-String "^package:").Line
    $expectedPattern = "name='$expectedPackage'.*versionCode='$expectedVersionCode'.*versionName='$expectedVersionName'"
    if ($packageLine -notmatch $expectedPattern) {
        throw ("APK metadata mismatch: " + $packageLine)
    }

    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $targetApk) | Out-Null
    # Copy as a binary file, then verify the destination independently.
    [System.IO.File]::Copy($builtApk, $targetApk, $false)
    $builtHash = (Get-FileHash $builtApk -Algorithm SHA256).Hash
    $hash = (Get-FileHash $targetApk -Algorithm SHA256).Hash
    if ($hash -ne $builtHash) {
        throw "Release copy integrity check failed: destination SHA-256 differs from build output."
    }

    $targetFingerprint = Get-CertificateSha256 $targetApk $apksigner
    if ($targetFingerprint -ne $baselineFingerprint) {
        throw "Release copy signature verification failed or certificate does not match DaunPOS 2.2.0."
    }

    $targetBadging = Invoke-NativeCommand { & $aapt dump badging $targetApk }
    if ($targetBadging.ExitCode -ne 0) { throw "Could not inspect copied release APK metadata." }
    $targetPackageLine = ($targetBadging.Output | Select-String "^package:").Line
    if ($targetPackageLine -notmatch $expectedPattern) {
        throw ("Copied release APK metadata mismatch: " + $targetPackageLine)
    }

    $sizeMb = [Math]::Round((Get-Item $targetApk).Length / 1MB, 2)

    Write-Host ""
    Write-Host "SIGNED RELEASE 2.3.0 SUCCESS"
    Write-Host "APK        : $targetApk"
    Write-Host "Version    : $expectedVersionName ($expectedVersionCode)"
    Write-Host "Size       : $sizeMb MB"
    Write-Host "SHA-256    : $hash"
    Write-Host "Certificate: MATCHES DaunPOS 2.2.0"
}
finally {
    Remove-Item Env:DAUNPOS_STORE_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:DAUNPOS_KEY_ALIAS -ErrorAction SilentlyContinue
    Remove-Item Env:DAUNPOS_KEY_PASSWORD -ErrorAction SilentlyContinue
    if ($storeSecure) { $storeSecure.Dispose() }
    if ($keySecure) { $keySecure.Dispose() }
    $storePlain = $null
    $keyPlain = $null
    if ($null -ne $originalJavaOptions) { $env:_JAVA_OPTIONS = $originalJavaOptions }
    Pop-Location
}
