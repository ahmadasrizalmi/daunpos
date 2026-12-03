$ErrorActionPreference = "Stop"
$tmpDir = "D:\9 KANDA\APPS Android\daunpos\dummy-projects\_seed_tmp"
New-Item -ItemType Directory -Force -Path $tmpDir | Out-Null

adb -s emulator-5554 shell am force-stop com.daunpos.app
Start-Sleep -Milliseconds 500

$dbList = adb -s emulator-5554 shell "su -c 'ls /data/data/com.daunpos.app/databases/daunpos_business_*.db'"
$dbFile = ($dbList -split "`n" | ForEach-Object { $_.Trim() } | Where-Object { $_ -like "*.db" } | Select-Object -First 1)
if (-not $dbFile) { throw "No Room DB found on emulator" }
Write-Host "Found template DB: $dbFile"

adb -s emulator-5554 shell "su -c 'cp $dbFile /sdcard/template_v9.db && chmod 666 /sdcard/template_v9.db'"
adb -s emulator-5554 pull /sdcard/template_v9.db "$tmpDir\template_v9.db" | Out-Null

python "D:\9 KANDA\APPS Android\daunpos\dummy-projects\seed_3_categories.py"

$uid = (adb -s emulator-5554 shell "su -c 'stat -c %U /data/data/com.daunpos.app'").Trim()
Write-Host "App UID: $uid"

# Push 3 seeded DBs
foreach ($name in @("daunpos_business_demokuliner.db", "daunpos_business_demoretail.db", "daunpos_business_demojasa.db")) {
  adb -s emulator-5554 push "$tmpDir\$name" "/sdcard/$name" | Out-Null
  adb -s emulator-5554 shell "su -c 'rm -f /data/data/com.daunpos.app/databases/${name}-wal /data/data/com.daunpos.app/databases/${name}-shm && cp /sdcard/$name /data/data/com.daunpos.app/databases/$name && chown ${uid}:${uid} /data/data/com.daunpos.app/databases/$name && chmod 660 /data/data/com.daunpos.app/databases/$name'"
}

# Push prefs for demokuliner first
adb -s emulator-5554 push "$tmpDir\prefs_demokuliner.xml" "/sdcard/daunpos_prefs.xml" | Out-Null
adb -s emulator-5554 shell "su -c 'cp /sdcard/daunpos_prefs.xml /data/data/com.daunpos.app/shared_prefs/daunpos_workspace_registry_v1.xml && chown ${uid}:${uid} /data/data/com.daunpos.app/shared_prefs/daunpos_workspace_registry_v1.xml && chmod 660 /data/data/com.daunpos.app/shared_prefs/daunpos_workspace_registry_v1.xml'"

Write-Host "ALL 3 CATEGORY DATABASES DEPLOYED!"
