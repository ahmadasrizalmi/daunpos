/**
 * Asri Digital — Auto-Delivery Fulfillment Worker (Cloudflare Workers + KV + Mailketing API v2)
 * Mendukung BYOK Webhook dari DaunPOS untuk semua produk digital (DaunPOS, Assalam TV, Clickweb, Ebook, dll.)
 */

const DEFAULT_PRODUCTS = [
  {
    id: "daunpos-lifetime",
    sku: "daunpos-lifetime",
    keywords: ["daunpos", "kasir", "lifetime"],
    name: "DaunPOS — Lisensi Lifetime (APK Android)",
    downloadUrl: "https://drive.google.com/drive/u/0/folders/1l_ARepLuif14B40j8WoLBpL19amUG8uV",
    instructions: "1. Download file APK dari tombol di atas.<br>2. Buka file .apk di HP Android Anda dan izinkan <b>Install dari Sumber Tidak Dikenal</b>.<br>3. Buka DaunPOS dan mulai kelola usaha Anda!",
    protectLink: true,
    isDefault: true,
    licensePlan: "LIFETIME",
    licenseMaxDevices: 1
  },
  {
    id: "assalam-tv",
    sku: "assalam-tv",
    keywords: ["assalam", "masjid", "jadwal sholat"],
    name: "Assalam TV — Aplikasi Display Masjid",
    downloadUrl: "https://drive.google.com/drive/u/0/folders/1l_ARepLuif14B40j8WoLBpL19amUG8uV",
    instructions: "Install file APK di Android TV / STB Anda lalu aktifkan lisensi sesuai panduan.",
    protectLink: true,
    isDefault: false
  },
  {
    id: "clickweb-ext",
    sku: "clickweb",
    keywords: ["clickweb", "extension", "chrome"],
    name: "Clickweb Chrome Extension",
    downloadUrl: "https://drive.google.com/drive/u/0/folders/1l_ARepLuif14B40j8WoLBpL19amUG8uV",
    instructions: "Ekstrak file ZIP, buka <code>chrome://extensions</code>, aktifkan Developer Mode, lalu klik Load Unpacked.",
    protectLink: true,
    isDefault: false
  },
  {
    id: "ebook-digital",
    sku: "ebook",
    keywords: ["ebook", "buku", "panduan"],
    name: "E-Book & Modul Digital Asri Digital",
    downloadUrl: "https://drive.google.com/drive/u/0/folders/1l_ARepLuif14B40j8WoLBpL19amUG8uV",
    instructions: "Klik tombol di atas untuk mengunduh file PDF/E-Book Anda.",
    protectLink: true,
    isDefault: false
  }
];

function jsonResponse(data, status = 200) {
  return new Response(JSON.stringify(data, null, 2), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET, POST, PUT, DELETE, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, X-API-Key, Authorization"
    }
  });
}

function htmlResponse(html, status = 200) {
  return new Response(html, {
    status,
    headers: { "Content-Type": "text/html; charset=utf-8" }
  });
}

function getApiKey(request) {
  const headerKey = request.headers.get("X-API-Key") || request.headers.get("x-api-key");
  if (headerKey) return headerKey.trim();
  const auth = request.headers.get("Authorization") || "";
  if (auth.toLowerCase().startsWith("bearer ")) return auth.slice(7).trim();
  return "";
}

function isAuthorized(request, env) {
  const key = getApiKey(request);
  return Boolean(key && env.WEBHOOK_API_KEY && key === env.WEBHOOK_API_KEY);
}

function toBase64Url(bytes) {
  let binary = "";
  const arr = new Uint8Array(bytes);
  for (let i = 0; i < arr.length; i++) binary += String.fromCharCode(arr[i]);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function fromBase64Url(str) {
  const padded = str.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((str.length + 3) % 4);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes;
}

async function signToken(payloadObj, secret) {
  const payloadB64 = toBase64Url(new TextEncoder().encode(JSON.stringify(payloadObj)));
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"]
  );
  const sig = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(payloadB64));
  return `${payloadB64}.${toBase64Url(sig)}`;
}

async function verifyToken(token, secret) {
  const parts = String(token || "").split(".");
  if (parts.length !== 2) return null;
  const [payloadB64, sigB64] = parts;
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(secret),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["verify"]
  );
  const valid = await crypto.subtle.verify(
    "HMAC",
    key,
    fromBase64Url(sigB64),
    new TextEncoder().encode(payloadB64)
  );
  if (!valid) return null;
  const payload = JSON.parse(new TextDecoder().decode(fromBase64Url(payloadB64)));
  if (!payload.exp || Date.now() > payload.exp) return { expired: true, payload };
  return { expired: false, payload };
}

function normalizeDownloadUrl(url) {
  const trimmed = String(url || "").trim();
  const driveFileMatch = trimmed.match(/drive\.google\.com\/file\/d\/([a-zA-Z0-9_-]+)/);
  if (driveFileMatch) {
    return `https://drive.google.com/uc?export=download&id=${driveFileMatch[1]}`;
  }
  return trimmed;
}

async function loadProducts(env) {
  const raw = await env.DELIVERY_KV.get("products_v1");
  if (!raw) {
    await env.DELIVERY_KV.put("products_v1", JSON.stringify(DEFAULT_PRODUCTS));
    return DEFAULT_PRODUCTS;
  }
  try {
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) ? parsed : DEFAULT_PRODUCTS;
  } catch {
    return DEFAULT_PRODUCTS;
  }
}

async function appendLog(env, entry) {
  const raw = await env.DELIVERY_KV.get("logs_v1");
  let logs = [];
  try {
    if (raw) logs = JSON.parse(raw);
  } catch {
    logs = [];
  }
  logs.unshift({ ...entry, timestamp: new Date().toISOString() });
  await env.DELIVERY_KV.put("logs_v1", JSON.stringify(logs.slice(0, 50)));
}

function matchProductsForOrder(products, items, { fallback = true } = {}) {
  const matched = [];
  const seen = new Set();
  const safeItems = Array.isArray(items) ? items : [];

  for (const item of safeItems) {
    const sku = String(item?.sku || "").trim().toLowerCase();
    const name = String(item?.name || "").trim().toLowerCase();
    for (const prod of products) {
      if (seen.has(prod.id)) continue;
      const prodSku = String(prod.sku || "").trim().toLowerCase();
      const prodName = String(prod.name || "").trim().toLowerCase();
      const kws = Array.isArray(prod.keywords)
        ? prod.keywords.map((k) => String(k).trim().toLowerCase()).filter(Boolean)
        : [];
      const hitSku = sku && (sku === prodSku || sku === prod.id.toLowerCase());
      const hitName = name && (name.includes(prodSku) || prodName.includes(name) || kws.some((k) => name.includes(k)));
      if (hitSku || hitName) {
        matched.push(prod);
        seen.add(prod.id);
      }
    }
  }

  if (matched.length === 0 && fallback) {
    const def = products.find((p) => p.isDefault) || products[0];
    if (def) matched.push(def);
  }
  return matched;
}

const BRAND = {
  primary: "#10b981",
  gradientBtn: "linear-gradient(90deg, #81E2A4 0%, #F8F5C4 100%)",
  btnText: "#1e293b",
  dark: "#0f172a",
  text: "#475569",
  textBold: "#0f172a",
  textMuted: "#64748b",
  textLight: "#94a3b8",
  bg: "#f8fafc",
  bgBody: "#f1f5f9",
  border: "#e2e8f0",
  borderLight: "#f1f5f9",
  white: "#ffffff",
  font: "'Plus Jakarta Sans', -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif",
  headerBg: "background-color:#f8fafc;background-image:radial-gradient(circle at 80% 0%, rgba(167,243,208,0.4) 0%, transparent 50%), radial-gradient(circle at 10% 100%, rgba(186,230,253,0.4) 0%, transparent 50%)",
  shadow: "0 10px 25px -5px rgba(0,0,0,0.05), 0 8px 10px -6px rgba(0,0,0,0.01)",
  btnShadow: "0 6px 20px rgba(129,226,164,0.25), 0 2px 4px rgba(0,0,0,0.05)",
  cardShadow: "0 10px 15px -3px rgba(0,0,0,0.05), 0 4px 6px -4px rgba(0,0,0,0.05)"
};

function emailLayout(title, content, footerText = "") {
  return `<!DOCTYPE html>
<html lang="id">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700&display=swap" rel="stylesheet">
</head>
<body style="margin:0;padding:0;font-family:${BRAND.font};background:${BRAND.bgBody};-webkit-font-smoothing:antialiased;">
  <div style="max-width:600px;margin:40px auto;background:${BRAND.white};border-radius:20px;overflow:hidden;box-shadow:${BRAND.shadow};">
    <!-- Header -->
    <div style="${BRAND.headerBg};padding:40px 32px;text-align:center;border-bottom:1px solid ${BRAND.borderLight};">
      <img src="https://res.cloudinary.com/daj8fzinf/image/upload/q_auto/f_auto/v1779951905/logo_asri_digital_resize_mgkdqj.png" alt="ASRI Digital" style="max-width:160px;height:auto;display:inline-block;">
      <p style="color:${BRAND.textMuted};margin:12px 0 0;font-size:14px;font-weight:500;letter-spacing:0.02em;text-transform:uppercase;">${title}</p>
    </div>

    <!-- Body -->
    <div style="padding:40px 32px;">
      ${content}
    </div>

    <!-- Footer -->
    <div style="background:${BRAND.bg};padding:24px 32px;text-align:center;border-top:1px solid ${BRAND.borderLight};">
      ${footerText ? `<p style="color:${BRAND.textLight};font-size:13px;line-height:1.5;margin:0 0 12px;">${footerText}</p>` : ""}
      <p style="color:${BRAND.textLight};font-size:13px;margin:0;">© 2026 ASRI Digital. All rights reserved.</p>
    </div>
  </div>
</body>
</html>`;
}

function emailButton(text, url) {
  return `<div style="text-align:center;margin:28px 0;">
    <a href="${url}" style="display:inline-block;background:${BRAND.gradientBtn};color:${BRAND.btnText};padding:16px 40px;border-radius:50px;text-decoration:none;font-weight:700;font-size:16px;box-shadow:${BRAND.btnShadow};letter-spacing:-0.01em;">${text}</a>
  </div>`;
}

function emailOrderRow(label, value, highlight = false) {
  const valueStyle = highlight
    ? `color:${BRAND.primary};font-weight:800;font-size:20px;`
    : `color:${BRAND.textBold};font-weight:600;`;
  return `<tr>
    <td style="color:${BRAND.textMuted};padding:8px 0;font-size:14px;border-bottom:1px solid ${BRAND.borderLight};">${label}</td>
    <td style="${valueStyle}text-align:right;padding:8px 0;font-size:14px;border-bottom:1px solid ${BRAND.borderLight};">${value}</td>
  </tr>`;
}

function buildEmailHtml({ customerName, orderId, amount, deliveredItems }) {
  customerName = escapeHtml(customerName);
  orderId = escapeHtml(orderId);
  deliveredItems = deliveredItems.map((d) => ({ ...d, name: escapeHtml(d.name) }));
  const productSummary = deliveredItems.map((d) => d.name).join(", ");
  const formattedAmount = amount ? `Rp ${Number(amount).toLocaleString("id-ID")}` : "Gratis";

  const productBlocks = deliveredItems
    .map(
      (item) => `
      <div style="background:${BRAND.bg};border:1px dashed #cbd5e1;border-radius:16px;padding:24px;margin:24px 0;text-align:center;box-shadow:${BRAND.cardShadow};">
        <h3 style="color:${BRAND.primary};margin:0 0 8px;font-size:18px;font-weight:700;">${item.name}</h3>
        ${(item.licenseCodes || []).length ? `<p style="color:${BRAND.textMuted};margin:12px 0 4px;font-size:13px;">Kode lisensi Anda (masukkan saat aplikasi pertama dibuka):</p>${item.licenseCodes.map((c) => `<p style="font-family:monospace;font-size:22px;font-weight:800;letter-spacing:0.06em;color:${BRAND.dark};margin:4px 0;">${escapeHtml(c)}</p>`).join("")}<p style="color:${BRAND.textLight};margin:4px 0 0;font-size:12px;">Satu kode berlaku untuk satu HP.</p>` : ""}
        ${item.instructions ? `<p style="color:${BRAND.text};margin:10px 0 0;font-size:13.5px;line-height:1.6;text-align:left;">${item.instructions}</p>` : ""}
        ${emailButton("Download Sekarang", item.link)}
        <p style="color:${BRAND.textLight};margin:0;font-size:12px;">Link berlaku selama 48 jam. Mohon tidak membagikan link ini kepada pihak lain.</p>
      </div>`
    )
    .join("");

  return emailLayout(
    "Konfirmasi Pesanan",
    `
    <h2 style="font-size:22px;color:${BRAND.dark};margin:0 0 16px;font-weight:700;">
      Pembayaran Berhasil!
    </h2>

    <p style="color:${BRAND.text};line-height:1.7;font-size:15px;margin-bottom:12px;">
      Halo <strong>${customerName || "Pelanggan"}</strong>,
    </p>
    <p style="color:${BRAND.text};line-height:1.7;font-size:15px;">
      Terima kasih! Pesanan <strong>${productSummary}</strong> Anda telah kami terima dan siap diunduh.
    </p>

    <!-- Order Details -->
    <div style="background:${BRAND.white};border:1px solid ${BRAND.border};border-radius:16px;padding:24px;margin:28px 0;box-shadow:${BRAND.cardShadow};">
      <h3 style="font-size:12px;color:${BRAND.textLight};text-transform:uppercase;letter-spacing:0.08em;margin:0 0 16px;font-weight:700;">Detail Transaksi</h3>
      <table style="width:100%;border-collapse:collapse;">
        ${orderId ? emailOrderRow("Order ID", String(orderId)) : ""}
        ${emailOrderRow("Produk", productSummary)}
        ${emailOrderRow("Total Bayar", formattedAmount, true)}
      </table>
    </div>

    ${productBlocks}

    <div style="background:${BRAND.bg};border:1px solid ${BRAND.border};border-radius:14px;padding:16px 20px;margin:20px 0;text-align:center;">
      <p style="margin:0 0 8px;color:${BRAND.dark};font-size:14px;font-weight:700;">Panduan Instalasi &amp; Penggunaan Lengkap</p>
      <p style="margin:0 0 10px;color:${BRAND.textMuted};font-size:13px;">Pelajari cara setting QRIS suara, anti-fraud kamera audit, dan pantau omzet 2-arah via Telegram (@daunpos_bot):</p>
      <a href="https://asridigital.com/daunpos/panduan/" style="color:${BRAND.primary};font-weight:700;font-size:13.5px;text-decoration:none;">Buka Panduan Resmi DaunPOS →</a>
    </div>

    <p style="color:${BRAND.textLight};font-size:14px;text-align:center;margin:28px 0 0;line-height:1.6;">
      Jika ada pertanyaan, balas email ini atau hubungi kami via WhatsApp.
    </p>
  `,
    "Email ini dikirim otomatis oleh sistem Asri Digital."
  );
}

async function sendViaMailketing(env, { recipient, subject, htmlContent }) {
  const res = await fetch("https://api.mailketing.co.id/api/v2/send", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "X-Api-Token": env.MAILKETING_API_TOKEN
    },
    body: JSON.stringify({
      from_name: env.MAIL_FROM_NAME || "Asri Digital",
      from_email: env.MAIL_FROM_EMAIL || "halo@asridigital.com",
      subject,
      recipient,
      content: htmlContent
    })
  });
  const text = await res.text();
  let parsed = null;
  try {
    parsed = JSON.parse(text);
  } catch {
    parsed = { raw: text };
  }
  return { ok: res.ok, status: res.status, response: parsed };
}

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

// ==================== FILE PRODUK DIGITAL (upload dari DaunPOS) ====================
// Disimpan di KV (maks. 25 MB per nilai). URL publik memakai UUID acak sehingga tidak bisa ditebak.

const MAX_FILE_BYTES = 20 * 1024 * 1024;

function safeFileName(name) {
  const cleaned = String(name || "file").replace(/[\\/:*?"<>|\r\n\t]+/g, "-").trim().slice(0, 100);
  return cleaned || "file";
}

function ownFileId(origin, url) {
  const prefix = `${origin}/file/`;
  const s = String(url || "");
  if (!s.startsWith(prefix)) return null;
  const id = s.slice(prefix.length).split("/")[0];
  return /^[a-f0-9]{32}$/.test(id) ? id : null;
}

async function handleFileUpload(request, env, url) {
  if (!isAuthorized(request, env)) return jsonResponse({ ok: false, error: "Unauthorized: X-API-Key tidak cocok" }, 401);
  const name = safeFileName(url.searchParams.get("name") || "file.pdf");
  const type = (request.headers.get("Content-Type") || "application/octet-stream").split(";")[0].trim();
  const bytes = await request.arrayBuffer();
  if (!bytes.byteLength) return jsonResponse({ ok: false, error: "File kosong" }, 400);
  if (bytes.byteLength > MAX_FILE_BYTES) return jsonResponse({ ok: false, error: "File terlalu besar (maks. 20 MB)" }, 413);
  const id = crypto.randomUUID().replace(/-/g, "");
  await env.DELIVERY_KV.put(`file_${id}`, bytes, { metadata: { name, type, size: bytes.byteLength, uploadedAt: Date.now() } });
  return jsonResponse({
    ok: true,
    id,
    name,
    size: bytes.byteLength,
    url: `${url.origin}/file/${id}/${encodeURIComponent(name)}`
  });
}

async function handleFileDownload(env, path) {
  const id = path.slice("/file/".length).split("/")[0];
  if (!/^[a-f0-9]{32}$/.test(id)) return htmlResponse("<h2>File tidak ditemukan.</h2>", 404);
  const { value, metadata } = await env.DELIVERY_KV.getWithMetadata(`file_${id}`, { type: "arrayBuffer" });
  if (!value) return htmlResponse("<h2>File tidak ditemukan atau sudah dihapus.</h2>", 404);
  const name = safeFileName(metadata?.name || "file");
  return new Response(value, {
    headers: {
      "Content-Type": metadata?.type || "application/octet-stream",
      "Content-Disposition": `inline; filename="${name}"`,
      "Cache-Control": "private, max-age=300"
    }
  });
}

/** Ambil isi file dari KV (upload DaunPOS) atau dari link publik (Google Drive, dll.). */
async function loadFileBytes(env, origin, fileUrl, fallbackName) {
  const id = ownFileId(origin, fileUrl);
  if (id) {
    const { value, metadata } = await env.DELIVERY_KV.getWithMetadata(`file_${id}`, { type: "arrayBuffer" });
    if (!value) throw new Error("File di server sudah dihapus");
    return { bytes: value, type: metadata?.type || "application/octet-stream", name: metadata?.name || fallbackName };
  }
  const res = await fetch(normalizeDownloadUrl(fileUrl), { redirect: "follow" });
  if (!res.ok) throw new Error(`Link file tidak bisa diunduh (HTTP ${res.status})`);
  const type = (res.headers.get("Content-Type") || "application/octet-stream").split(";")[0].trim();
  if (type === "text/html") {
    throw new Error("Link mengarah ke halaman web, bukan file. Set Google Drive ke 'Siapa saja yang memiliki link' atau upload file dari aplikasi");
  }
  const bytes = await res.arrayBuffer();
  if (bytes.byteLength > 100 * 1024 * 1024) throw new Error("File lebih dari 100 MB (batas dokumen WhatsApp)");
  const disposition = res.headers.get("Content-Disposition") || "";
  const dispName = (disposition.match(/filename\*?=(?:UTF-8'')?"?([^";]+)"?/i) || [])[1];
  return { bytes, type, name: fallbackName || (dispName ? decodeURIComponent(dispName) : "file") };
}

// ==================== WHATSAPP CLOUD API RESMI (Meta) ====================
// Secret: WA_ACCESS_TOKEN (System User token permanen). Vars: WA_PHONE_NUMBER_ID, WA_TEMPLATE_NAME,
// WA_TEMPLATE_LANG, WA_GRAPH_VERSION. Template wajib: header DOCUMENT + body 3 variabel
// ({{1}} nama pelanggan, {{2}} nama toko, {{3}} nama file/produk).

const WA_DOCUMENT_TYPES = new Set([
  "application/pdf",
  "text/plain",
  "application/msword",
  "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
  "application/vnd.ms-excel",
  "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
  "application/vnd.ms-powerpoint",
  "application/vnd.openxmlformats-officedocument.presentationml.presentation"
]);
const WA_IMAGE_TYPES = new Set(["image/jpeg", "image/png"]);
const WA_IMAGE_MAX_BYTES = 5 * 1024 * 1024;

function waConfig(env) {
  return {
    token: env.WA_ACCESS_TOKEN || "",
    phoneId: env.WA_PHONE_NUMBER_ID || "",
    template: env.WA_TEMPLATE_NAME || "kirim_file_pesanan",
    templateImage: env.WA_TEMPLATE_IMAGE || "kirim_gambar_pesanan",
    templateService: env.WA_TEMPLATE_SERVICE || "hasil_jasa_link",
    templateLicense: env.WA_TEMPLATE_LICENSE || "kirim_lisensi_aplikasi",
    lang: env.WA_TEMPLATE_LANG || "id",
    version: env.WA_GRAPH_VERSION || "v25.0"
  };
}

function waConfigured(env) {
  const cfg = waConfig(env);
  return Boolean(cfg.token && cfg.phoneId);
}

function normalizeWaNumber(raw) {
  let digits = String(raw || "").replace(/\D/g, "");
  if (!digits) return "";
  if (digits.startsWith("0")) digits = "62" + digits.slice(1);
  else if (digits.startsWith("8")) digits = "62" + digits;
  return digits.length >= 10 && digits.length <= 15 ? digits : "";
}

/** Parameter template WA tidak boleh berisi baris baru/tab atau spasi beruntun. */
function waParam(text, fallback, max = 200) {
  const clean = String(text || "").replace(/\s+/g, " ").trim().slice(0, max);
  return clean || fallback;
}

function waErrorMessage(data, status) {
  const e = data?.error;
  if (!e) return `HTTP ${status}`;
  const detail = e.error_data?.details ? ` — ${e.error_data.details}` : "";
  return `${e.message || "Error"} (kode ${e.code ?? status})${detail}`;
}

/** Tentukan jenis lampiran WhatsApp: "document" (PDF/Office) atau "image" (JPG/PNG). */
function waMediaKind(type, name) {
  if (WA_IMAGE_TYPES.has(type)) return { kind: "image", type };
  if (WA_DOCUMENT_TYPES.has(type)) return { kind: "document", type };
  if (/\.pdf$/i.test(name || "")) return { kind: "document", type: "application/pdf" };
  if (/\.jpe?g$/i.test(name || "")) return { kind: "image", type: "image/jpeg" };
  if (/\.png$/i.test(name || "")) return { kind: "image", type: "image/png" };
  throw new Error(`Tipe file ${type} tidak didukung WhatsApp (gunakan PDF, JPG, atau PNG)`);
}

async function waUploadMedia(cfg, { bytes, type, name }) {
  const form = new FormData();
  form.append("messaging_product", "whatsapp");
  form.append("type", type);
  form.append("file", new Blob([bytes], { type }), name);
  const res = await fetch(`https://graph.facebook.com/${cfg.version}/${cfg.phoneId}/media`, {
    method: "POST",
    headers: { Authorization: `Bearer ${cfg.token}` },
    body: form
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok || !data.id) throw new Error(`Upload media WhatsApp gagal: ${waErrorMessage(data, res.status)}`);
  return data.id;
}

async function waSendMediaTemplate(cfg, { to, template, kind, mediaId, fileName, bodyTexts }) {
  const media = kind === "image" ? { id: mediaId } : { id: mediaId, filename: fileName };
  const payload = {
    messaging_product: "whatsapp",
    recipient_type: "individual",
    to,
    type: "template",
    template: {
      name: template,
      language: { code: cfg.lang },
      components: [
        { type: "header", parameters: [{ type: kind, [kind]: media }] },
        { type: "body", parameters: bodyTexts.map((text) => ({ type: "text", text })) }
      ]
    }
  };
  const res = await fetch(`https://graph.facebook.com/${cfg.version}/${cfg.phoneId}/messages`, {
    method: "POST",
    headers: { Authorization: `Bearer ${cfg.token}`, "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(`Kirim WhatsApp gagal: ${waErrorMessage(data, res.status)}`);
  return data.messages?.[0]?.id || "";
}

/** Unduh file, unggah ke Meta, lalu kirim template sesuai jenis file (dokumen/gambar). */
async function waSendFile(env, origin, cfg, { to, fileUrl, fileName, templates, bodyTexts }) {
  const file = await loadFileBytes(env, origin, fileUrl, fileName);
  const name = safeFileName(fileName || file.name || "file");
  const media = waMediaKind(file.type, name);
  if (media.kind === "image" && file.bytes.byteLength > WA_IMAGE_MAX_BYTES) {
    throw new Error("Gambar lebih dari 5 MB (batas gambar WhatsApp). Kecilkan ukuran foto");
  }
  const mediaId = await waUploadMedia(cfg, { bytes: file.bytes, type: media.type, name });
  // Daftar template dicoba berurutan: template pertama yang sudah disetujui Meta yang dipakai.
  const list = String(media.kind === "image" ? templates.image : templates.document)
    .split(",").map((s) => s.trim()).filter(Boolean);
  let lastErr;
  for (const template of list) {
    try {
      return await waSendMediaTemplate(cfg, { to, template, kind: media.kind, mediaId, fileName: name, bodyTexts });
    } catch (err) {
      lastErr = err;
      // 132001 = template tidak ada / belum disetujui untuk bahasa ini; coba template berikutnya.
      if (!/132001|132000|does not exist|not approved/i.test(String(err.message))) throw err;
    }
  }
  throw lastErr || new Error("Tidak ada template WhatsApp yang tersedia");
}

function fileLabel(fileName, fallback) {
  return (fileName || "").replace(/\.[a-z0-9]{2,5}$/i, "").replace(/[-_]+/g, " ").trim() || fallback;
}

async function sendDigitalItemsViaWhatsApp(env, origin, { to, customerName, storeName, items }) {
  const cfg = waConfig(env);
  if (!cfg.token || !cfg.phoneId) {
    return { ok: false, to, error: "WhatsApp API belum dikonfigurasi di server (WA_ACCESS_TOKEN / WA_PHONE_NUMBER_ID)" };
  }
  const sent = [];
  const errors = [];
  // Batasi 3 file per transaksi agar tidak dianggap spam dan menjaga biaya per pesan.
  for (const item of items.slice(0, 3)) {
    try {
      // Aplikasi berlisensi (APK tidak bisa dikirim sebagai dokumen WA): kirim kode + link unduh.
      if ((item.licenseCodes || []).length) {
        const messageId = await waSendTextTemplate(cfg, {
          to,
          template: cfg.templateLicense,
          bodyTexts: [
            waParam(customerName, "Pelanggan"),
            waParam(item.name, "Aplikasi"),
            waParam(item.licenseCodes.join(", "), "-"),
            waParam(item.link, item.link, 600)
          ]
        });
        sent.push({ name: item.name, messageId, license: true });
        continue;
      }
      const messageId = await waSendFile(env, origin, cfg, {
        to,
        fileUrl: item.downloadUrl,
        fileName: item.fileName,
        templates: { document: cfg.template, image: cfg.templateImage },
        bodyTexts: [
          waParam(customerName, "Pelanggan"),
          waParam(storeName, "Toko Kami"),
          waParam(fileLabel(item.fileName, item.name), "file pesanan")
        ]
      });
      sent.push({ name: item.name, messageId });
    } catch (err) {
      errors.push(`${item.name}: ${err.message || err}`);
    }
  }
  return { ok: sent.length > 0, to, sent, error: errors.length ? errors.join("; ") : null };
}

// ==================== HASIL PEKERJAAN JASA ====================
// Dipanggil dari DaunPOS (Jasa > detail invoice > Kirim Hasil). Isi: link Google Drive hasil pekerjaan + catatan.
// Template teks WA_TEMPLATE_SERVICE (default "hasil_jasa_link"): {{1}} nama, {{2}} layanan, {{3}} toko, {{4}} link + catatan.

function formatRpPlain(n) {
  return `Rp${Number(n || 0).toLocaleString("id-ID")}`;
}

function buildServiceNote({ note, galleryUrl, balance }) {
  const parts = [`Link hasil: ${galleryUrl}`];
  if (note) parts.push(String(note).trim());
  if (Number(balance) > 0) parts.push(`Sisa pembayaran ${formatRpPlain(balance)}`);
  return parts.join(" | ");
}

async function waSendTextTemplate(cfg, { to, template, bodyTexts }) {
  const res = await fetch(`https://graph.facebook.com/${cfg.version}/${cfg.phoneId}/messages`, {
    method: "POST",
    headers: { Authorization: `Bearer ${cfg.token}`, "Content-Type": "application/json" },
    body: JSON.stringify({
      messaging_product: "whatsapp",
      recipient_type: "individual",
      to,
      type: "template",
      template: {
        name: template,
        language: { code: cfg.lang },
        components: [{ type: "body", parameters: bodyTexts.map((text) => ({ type: "text", text })) }]
      }
    })
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(`Kirim WhatsApp gagal: ${waErrorMessage(data, res.status)}`);
  return data.messages?.[0]?.id || "";
}

function buildServiceEmailHtml({ customerName, storeName, serviceName, orderId, note, galleryUrl, balance }) {
  const safe = (s) => escapeHtml(s);
  return emailLayout(
    "Hasil Pekerjaan",
    `
    <h2 style="font-size:22px;color:${BRAND.dark};margin:0 0 16px;font-weight:700;">Pekerjaan Anda sudah selesai</h2>
    <p style="color:${BRAND.text};line-height:1.7;font-size:15px;">Halo <strong>${safe(customerName)}</strong>,</p>
    <p style="color:${BRAND.text};line-height:1.7;font-size:15px;">
      Pekerjaan <strong>${safe(serviceName)}</strong> dari <strong>${safe(storeName)}</strong>${orderId ? ` (invoice ${safe(orderId)})` : ""} sudah selesai. Hasilnya bisa dibuka lewat tombol di bawah.
    </p>
    ${note ? `<p style="color:${BRAND.text};line-height:1.7;font-size:15px;">${safe(note)}</p>` : ""}
    ${Number(balance) > 0 ? `<p style="color:${BRAND.textBold};font-size:15px;font-weight:700;">Sisa pembayaran: ${formatRpPlain(balance)}</p>` : ""}
    ${emailButton("Buka Hasil Pekerjaan", safe(galleryUrl))}
  `,
    `Email ini dikirim otomatis oleh DaunPOS atas nama ${safe(storeName)}.`
  );
}

async function handleServiceResult(request, env) {
  if (!isAuthorized(request, env)) return jsonResponse({ ok: false, error: "Unauthorized: X-API-Key tidak cocok" }, 401);
  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ ok: false, error: "Body JSON tidak valid" }, 400);
  }
  const galleryUrl = String(body.gallery_url || "").trim();
  if (!/^https:\/\//i.test(galleryUrl)) {
    return jsonResponse({ ok: false, error: "Isi link hasil (Google Drive) yang diawali https://" }, 400);
  }
  const recipient = String(body.customer_email || "").trim();
  const waTo = normalizeWaNumber(body.customer_phone || "");
  const requested = Array.isArray(body.channels) ? body.channels.map((c) => String(c).toLowerCase()) : [];
  const wantEmail = requested.includes("email") && recipient.includes("@");
  const wantWa = requested.includes("whatsapp") && Boolean(waTo);
  if (!wantEmail && !wantWa) {
    return jsonResponse({ ok: false, error: "Isi email atau No. WhatsApp pelanggan yang valid" }, 400);
  }
  const customerName = String(body.customer_name || "Pelanggan");
  const storeName = String(body.store_name || "Toko Kami");
  const serviceName = String(body.service_name || "Layanan");
  const channels = {};

  if (wantWa) {
    const cfg = waConfig(env);
    if (!cfg.token || !cfg.phoneId) {
      channels.whatsapp = { ok: false, to: waTo, error: "WhatsApp API belum dikonfigurasi di server" };
    } else {
      try {
        const messageId = await waSendTextTemplate(cfg, {
          to: waTo,
          template: cfg.templateService,
          bodyTexts: [
            waParam(customerName, "Pelanggan"),
            waParam(serviceName, "Layanan"),
            waParam(storeName, "Toko Kami"),
            waParam(buildServiceNote({ note: body.note, galleryUrl, balance: body.balance }), galleryUrl, 700)
          ]
        });
        channels.whatsapp = { ok: true, to: waTo, sent: [{ name: serviceName, messageId }], error: null };
      } catch (err) {
        channels.whatsapp = { ok: false, to: waTo, error: err.message || String(err) };
      }
    }
  }

  if (wantEmail) {
    const mk = await sendViaMailketing(env, {
      recipient,
      subject: `Hasil ${serviceName} dari ${storeName}`,
      htmlContent: buildServiceEmailHtml({
        customerName, storeName, serviceName, orderId: body.order_id || "", note: body.note, galleryUrl, balance: body.balance
      })
    });
    channels.email = {
      ok: mk.ok,
      to: recipient,
      error: mk.ok ? null : (mk.response?.message || mk.response?.raw || `HTTP ${mk.status}`)
    };
  }

  const anyOk = Object.values(channels).some((c) => c.ok);
  await appendLog(env, {
    orderId: body.order_id || "",
    recipient: [wantEmail ? recipient : null, wantWa ? `wa:${waTo}` : null].filter(Boolean).join(", "),
    products: [`Hasil: ${serviceName}`],
    ok: anyOk,
    status: anyOk ? 200 : 502,
    error: Object.entries(channels).filter(([, c]) => !c.ok).map(([k, c]) => `${k}: ${c.error}`).join(" | ") || null
  });
  return jsonResponse({ ok: anyOk, error: anyOk ? undefined : "Semua channel pengiriman gagal", channels }, anyOk ? 200 : 502);
}

// ==================== LISENSI APK (sementara, sebelum rilis Play Store) ====================
// Kode lisensi per pembeli, terikat ke N perangkat. Token ditandatangani ECDSA P-256 (secret LICENSE_PRIVATE_JWK);
// aplikasi memverifikasi offline dengan public key yang ditanam di APK.

const LICENSE_TOKEN_DAYS = 30;
const LICENSE_PLANS = new Set(["LIFETIME", "PRO", "PLUS"]);
const LICENSE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

function generateLicenseCode() {
  const bytes = crypto.getRandomValues(new Uint8Array(12));
  const chars = Array.from(bytes, (b) => LICENSE_ALPHABET[b % LICENSE_ALPHABET.length]).join("");
  return `DPOS-${chars.slice(0, 4)}-${chars.slice(4, 8)}-${chars.slice(8, 12)}`;
}

function normalizeLicenseCode(raw) {
  const clean = String(raw || "").toUpperCase().replace(/[^A-Z0-9]/g, "");
  const body = clean.startsWith("DPOS") ? clean.slice(4) : clean;
  if (body.length !== 12) return "";
  return `DPOS-${body.slice(0, 4)}-${body.slice(4, 8)}-${body.slice(8, 12)}`;
}

async function signLicenseToken(env, payload) {
  if (!env.LICENSE_PRIVATE_JWK) throw new Error("LICENSE_PRIVATE_JWK belum diset di server");
  const key = await crypto.subtle.importKey(
    "jwk",
    JSON.parse(env.LICENSE_PRIVATE_JWK),
    { name: "ECDSA", namedCurve: "P-256" },
    false,
    ["sign"]
  );
  const payloadB64 = toBase64Url(new TextEncoder().encode(JSON.stringify(payload)));
  const sig = await crypto.subtle.sign({ name: "ECDSA", hash: "SHA-256" }, key, new TextEncoder().encode(payloadB64));
  return `${payloadB64}.${toBase64Url(sig)}`;
}

async function loadLicense(env, code) {
  const raw = code ? await env.DELIVERY_KV.get(`lic_${code}`) : null;
  return raw ? JSON.parse(raw) : null;
}

async function saveLicense(env, lic) {
  await env.DELIVERY_KV.put(`lic_${lic.code}`, JSON.stringify(lic));
}

async function createLicense(env, { name, phone, email, note, plan, maxDevices, orderId }) {
  let code = generateLicenseCode();
  while (await env.DELIVERY_KV.get(`lic_${code}`)) code = generateLicenseCode();
  const lic = {
    code,
    name: String(name || "").trim().slice(0, 80) || "Pembeli DaunPOS",
    phone: String(phone || "").trim().slice(0, 30),
    email: String(email || "").trim().slice(0, 120),
    note: String(note || "").trim().slice(0, 200),
    plan: LICENSE_PLANS.has(String(plan || "").toUpperCase()) ? String(plan).toUpperCase() : "LIFETIME",
    maxDevices: Math.min(Math.max(parseInt(maxDevices, 10) || 1, 1), 5),
    orderId: String(orderId || ""),
    devices: [],
    revoked: false,
    createdAt: Date.now()
  };
  await saveLicense(env, lic);
  return lic;
}

/**
 * Buat kode lisensi otomatis untuk produk admin yang punya licensePlan dan cocok EKSPLISIT
 * dengan item pesanan (bukan produk default/fallback). Idempoten per order_id + produk,
 * jadi webhook yang terkirim ulang tidak membuat kode ganda.
 */
async function issueLicensesForOrder(env, products, body) {
  const items = Array.isArray(body.items) ? body.items : [];
  const licensed = products.filter((p) => p.licensePlan);
  const issued = [];
  for (const prod of licensed) {
    const hits = items.filter((item) => matchProductsForOrder([prod], [item], { fallback: false }).length > 0);
    if (!hits.length) continue;
    const qty = Math.min(hits.reduce((n, i) => n + Math.max(parseInt(i.qty, 10) || 1, 1), 0), 10);
    const orderKey = `lic_order_${String(body.order_id || "").slice(0, 60)}_${prod.id}`;
    let codes = [];
    const existing = body.order_id ? await env.DELIVERY_KV.get(orderKey) : null;
    if (existing) {
      codes = JSON.parse(existing);
    } else {
      for (let i = 0; i < qty; i++) {
        const lic = await createLicense(env, {
          name: body.customer_name,
          phone: body.customer_phone,
          email: body.customer_email,
          note: `Otomatis dari pesanan ${body.order_id || "-"}`,
          plan: prod.licensePlan,
          maxDevices: prod.licenseMaxDevices || 1,
          orderId: body.order_id
        });
        codes.push(lic.code);
      }
      if (body.order_id) await env.DELIVERY_KV.put(orderKey, JSON.stringify(codes));
    }
    issued.push({ productId: prod.id, codes });
  }
  return issued;
}

async function handleLicenseActivate(request, env) {
  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ ok: false, error: "Body JSON tidak valid" }, 400);
  }
  const code = normalizeLicenseCode(body.code);
  const deviceId = String(body.device_id || "").trim().slice(0, 128);
  if (!code) return jsonResponse({ ok: false, error: "Format kode lisensi salah (contoh: DPOS-ABCD-EFGH-JKLM)" }, 400);
  if (deviceId.length < 8) return jsonResponse({ ok: false, error: "ID perangkat tidak valid" }, 400);

  const lic = await loadLicense(env, code);
  if (!lic) return jsonResponse({ ok: false, error: "Kode lisensi tidak ditemukan" }, 404);
  if (lic.revoked) return jsonResponse({ ok: false, error: "Lisensi ini sudah dinonaktifkan. Hubungi Asri Digital" }, 403);

  const devices = Array.isArray(lic.devices) ? lic.devices : [];
  const now = Date.now();
  let device = devices.find((d) => d.id === deviceId);
  if (!device) {
    if (devices.length >= (lic.maxDevices || 1)) {
      return jsonResponse({
        ok: false,
        error: "Kode lisensi sudah dipakai di HP lain. Hubungi Asri Digital untuk pindah perangkat"
      }, 409);
    }
    device = { id: deviceId, model: String(body.device_model || "").slice(0, 80), activatedAt: now };
    devices.push(device);
  }
  device.lastSeen = now;
  device.appVersion = String(body.app_version || "").slice(0, 20);
  lic.devices = devices;
  await saveLicense(env, lic);

  const token = await signLicenseToken(env, {
    c: lic.code,
    d: deviceId,
    p: lic.plan,
    n: lic.name,
    iat: now,
    exp: now + LICENSE_TOKEN_DAYS * 24 * 60 * 60 * 1000
  });
  return jsonResponse({ ok: true, token, plan: lic.plan, name: lic.name });
}

async function handleAdminLicenses(request, env, path) {
  if (!isAuthorized(request, env)) return jsonResponse({ error: "Unauthorized" }, 401);
  if (path === "/api/admin/licenses" && request.method === "GET") {
    const list = await env.DELIVERY_KV.list({ prefix: "lic_" });
    const items = [];
    for (const k of list.keys) {
      const raw = await env.DELIVERY_KV.get(k.name);
      if (raw) items.push(JSON.parse(raw));
    }
    items.sort((a, b) => (b.createdAt || 0) - (a.createdAt || 0));
    return jsonResponse({ licenses: items });
  }
  let body = {};
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ error: "Body JSON tidak valid" }, 400);
  }
  if (path === "/api/admin/licenses" && request.method === "POST") {
    const lic = await createLicense(env, {
      name: body.name,
      phone: body.phone,
      note: body.note,
      plan: body.plan,
      maxDevices: body.max_devices
    });
    return jsonResponse({ ok: true, license: lic });
  }
  const code = normalizeLicenseCode(body.code);
  const lic = await loadLicense(env, code);
  if (!lic) return jsonResponse({ error: "Lisensi tidak ditemukan" }, 404);
  if (path === "/api/admin/licenses/reset") {
    lic.devices = [];
  } else if (path === "/api/admin/licenses/revoke") {
    lic.revoked = body.revoked !== false;
  } else {
    return jsonResponse({ error: "Not Found" }, 404);
  }
  await saveLicense(env, lic);
  return jsonResponse({ ok: true, license: lic });
}

// ==================== TELEGRAM MONITOR 2-ARAH (@daunpos_bot) ====================

async function tgCall(env, method, payload) {
  if (!env.TELEGRAM_BOT_TOKEN) return { ok: false, error: "TELEGRAM_BOT_TOKEN not set" };
  const res = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/${method}`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload)
  });
  return res.json().catch(() => ({ ok: false }));
}

async function tgSendDocument(env, chatId, filename, csvText, caption) {
  if (!env.TELEGRAM_BOT_TOKEN) return { ok: false };
  const form = new FormData();
  form.append("chat_id", String(chatId));
  form.append("caption", caption || "");
  form.append("document", new Blob([csvText], { type: "text/csv;charset=utf-8" }), filename);
  const res = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_BOT_TOKEN}/sendDocument`, {
    method: "POST",
    body: form
  });
  return res.json().catch(() => ({ ok: false }));
}

function getWibDateParts(ts = Date.now()) {
  const wib = new Date(ts + 7 * 60 * 60 * 1000);
  const yyyy = wib.getUTCFullYear();
  const mm = String(wib.getUTCMonth() + 1).padStart(2, "0");
  const dd = String(wib.getUTCDate()).padStart(2, "0");
  return { dayKey: `${yyyy}-${mm}-${dd}`, monthKey: `${yyyy}-${mm}`, label: `${dd}/${mm}/${yyyy}` };
}

function formatRp(n) {
  return `Rp ${Number(n || 0).toLocaleString("id-ID")}`;
}

async function loadChatBindings(env, chatId) {
  const raw = await env.DELIVERY_KV.get(`tg_chat_${chatId}`);
  if (!raw) return [];
  try {
    const arr = JSON.parse(raw);
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

async function saveChatBindings(env, chatId, bindings) {
  await env.DELIVERY_KV.put(`tg_chat_${chatId}`, JSON.stringify(bindings));
}

async function loadBizSales(env, syncToken) {
  const raw = await env.DELIVERY_KV.get(`tg_sales_${syncToken}`);
  if (!raw) return [];
  try {
    const arr = JSON.parse(raw);
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

async function loadBizAudits(env, syncToken) {
  const raw = await env.DELIVERY_KV.get(`tg_audit_${syncToken}`);
  if (!raw) return [];
  try {
    const arr = JSON.parse(raw);
    return Array.isArray(arr) ? arr : [];
  } catch {
    return [];
  }
}

async function handleTelegramWebhook(request, env) {
  let update;
  try {
    update = await request.json();
  } catch {
    return jsonResponse({ ok: true });
  }
  const msg = update?.message;
  if (!msg || !msg.chat || !msg.text) return jsonResponse({ ok: true });

  const chatId = msg.chat.id;
  const chatTitle = msg.chat.title || msg.from?.first_name || "Owner";
  const text = String(msg.text || "").trim();
  const cmd = text.split(/\s+/)[0].toLowerCase().replace(/@\w+$/, "");

  if (cmd === "/start" || cmd === "/help") {
    await tgCall(env, "sendMessage", {
      chat_id: chatId,
      parse_mode: "HTML",
      text:
        `🌿 <b>DaunPOS Owner Monitor (@daunpos_bot)</b>\n\n` +
        `Pantau omzet & anti-fraud toko Anda secara real-time langsung dari Telegram (2 arah).\n\n` +
        `<b>Cara Hubungkan (30 detik):</b>\n` +
        `1. Ketik /kode untuk mendapatkan Kode Pairing 6 digit.\n` +
        `2. Buka <b>DaunPOS → Notifikasi & Audio Suara → Pantau via Telegram</b>.\n` +
        `3. Masukkan kode 6 digit lalu ketuk <b>Hubungkan</b>.\n\n` +
        `<b>Perintah Laporan:</b>\n` +
        `• /kode — Buat kode pairing 6 digit\n` +
        `• /hari_ini — Rekap penjualan hari ini\n` +
        `• /bulan_ini — Rekap penjualan bulan ini & produk terlaris\n` +
        `• /fraud — Log pembatalan nota & anti-fraud terbaru\n` +
        `• /export — Unduh file CSV laporan transaksi\n` +
        `• /status — Lihat daftar toko yang terhubung\n` +
        `• /putus — Putuskan semua toko dari chat ini`
    });
    return jsonResponse({ ok: true });
  }

  if (cmd === "/kode") {
    const code = String(Math.floor(100000 + Math.random() * 900000));
    await env.DELIVERY_KV.put(
      `tg_pair_${code}`,
      JSON.stringify({ chatId, chatTitle, createdAt: Date.now() }),
      { expirationTtl: 900 }
    );
    await tgCall(env, "sendMessage", {
      chat_id: chatId,
      parse_mode: "HTML",
      text:
        `🔑 <b>Kode Pairing DaunPOS Anda:</b>\n\n` +
        `<code>${code}</code>\n\n` +
        `Masukkan kode ini di aplikasi <b>DaunPOS → Pengaturan → Notifikasi & Audio Suara → Pantau via Telegram</b>.\n` +
        `<i>Berlaku 15 menit.</i>`
    });
    return jsonResponse({ ok: true });
  }

  const bindings = await loadChatBindings(env, chatId);

  if (cmd === "/status") {
    if (bindings.length === 0) {
      await tgCall(env, "sendMessage", {
        chat_id: chatId,
        text: "Belum ada toko DaunPOS yang terhubung ke chat ini. Ketik /kode untuk menghubungkan."
      });
    } else {
      const list = bindings.map((b, i) => `${i + 1}. <b>${b.storeName}</b> (ID: <code>${b.businessId}</code>)`).join("\n");
      await tgCall(env, "sendMessage", {
        chat_id: chatId,
        parse_mode: "HTML",
        text: `🏪 <b>Toko Terhubung (${bindings.length}):</b>\n${list}`
      });
    }
    return jsonResponse({ ok: true });
  }

  if (cmd === "/putus") {
    for (const b of bindings) {
      await env.DELIVERY_KV.delete(`tg_token_${b.syncToken}`);
    }
    await saveChatBindings(env, chatId, []);
    await tgCall(env, "sendMessage", {
      chat_id: chatId,
      text: "✅ Semua koneksi toko DaunPOS dari chat ini telah diputus."
    });
    return jsonResponse({ ok: true });
  }

  if (bindings.length === 0) {
    await tgCall(env, "sendMessage", {
      chat_id: chatId,
      text: "Belum ada toko terhubung. Ketik /kode lalu masukkan kodenya di aplikasi DaunPOS."
    });
    return jsonResponse({ ok: true });
  }

  if (cmd === "/hari_ini" || cmd === "/bulan_ini") {
    const { dayKey, monthKey, label } = getWibDateParts();
    const isDaily = cmd === "/hari_ini";
    const sections = [];

    for (const b of bindings) {
      const sales = await loadBizSales(env, b.syncToken);
      const filtered = sales.filter((s) => {
        const p = getWibDateParts(s.timestamp || Date.now());
        return isDaily ? p.dayKey === dayKey : p.monthKey === monthKey;
      });
      const paid = filtered.filter((s) => s.status !== "CANCELLED");
      const cancelled = filtered.filter((s) => s.status === "CANCELLED");
      const totalOmzet = paid.reduce((acc, s) => acc + Number(s.amount || 0), 0);
      const byMethod = {};
      const itemQty = {};
      for (const s of paid) {
        const m = s.paymentMethod || "Tunai";
        byMethod[m] = (byMethod[m] || 0) + Number(s.amount || 0);
        for (const it of (s.items || [])) {
          const nm = it.name || "Produk";
          itemQty[nm] = (itemQty[nm] || 0) + Number(it.qty || 1);
        }
      }
      const methodLines = Object.entries(byMethod)
        .map(([k, v]) => `   • ${k}: <b>${formatRp(v)}</b>`)
        .join("\n") || "   • Belum ada transaksi";
      const topItems = Object.entries(itemQty)
        .sort((a, b2) => b2[1] - a[1])
        .slice(0, 5)
        .map(([k, q], idx) => `   ${idx + 1}. ${k} (${q}x)`)
        .join("\n");

      sections.push(
        `🏪 <b>${b.storeName}</b>\n` +
        `💰 Omzet: <b>${formatRp(totalOmzet)}</b> (${paid.length} nota)\n` +
        `${methodLines}\n` +
        `🚫 Void/Batal: ${cancelled.length} nota` +
        (!isDaily && topItems ? `\n🔥 <b>Top Produk:</b>\n${topItems}` : "")
      );
    }

    await tgCall(env, "sendMessage", {
      chat_id: chatId,
      parse_mode: "HTML",
      text:
        `📊 <b>Laporan ${isDaily ? `Hari Ini (${label})` : `Bulan Ini (${monthKey})`}</b>\n\n` +
        sections.join("\n\n")
    });
    return jsonResponse({ ok: true });
  }

  if (cmd === "/fraud") {
    const sections = [];
    for (const b of bindings) {
      const audits = await loadBizAudits(env, b.syncToken);
      const latest = audits.slice(0, 8);
      if (latest.length === 0) {
        sections.push(`🏪 <b>${b.storeName}</b>\n✅ Tidak ada catatan void/anti-fraud.`);
      } else {
        const lines = latest.map((a) => {
          const dt = getWibDateParts(a.timestamp || Date.now()).label;
          return `• [${dt}] <b>${a.summary || a.action}</b>${a.amount ? ` (${formatRp(a.amount)})` : ""}\n  <i>${a.detail || ""}</i>`;
        }).join("\n");
        sections.push(`🏪 <b>${b.storeName}</b>\n${lines}`);
      }
    }
    await tgCall(env, "sendMessage", {
      chat_id: chatId,
      parse_mode: "HTML",
      text: `🚨 <b>Log Anti-Fraud & Pembatalan Terbaru</b>\n\n${sections.join("\n\n")}`
    });
    return jsonResponse({ ok: true });
  }

  if (cmd === "/export") {
    const { dayKey } = getWibDateParts();
    const rows = ["Toko,Waktu_WIB,Order_ID,Metode,Status,Total,Pelanggan,Item"];
    for (const b of bindings) {
      const sales = await loadBizSales(env, b.syncToken);
      for (const s of sales) {
        const dt = new Date((s.timestamp || Date.now()) + 7 * 3600 * 1000).toISOString().replace("T", " ").slice(0, 19);
        const itemStr = (s.items || []).map((i) => `${i.name} x${i.qty}`).join("; ").replace(/"/g, "'");
        rows.push(`"${b.storeName}","${dt}","${s.orderId || ""}","${s.paymentMethod || ""}","${s.status || "PAID"}",${Number(s.amount || 0)},"${(s.customerName || "").replace(/"/g, "'")}","${itemStr}"`);
      }
    }
    await tgSendDocument(
      env,
      chatId,
      `laporan-daunpos-${dayKey}.csv`,
      rows.join("\n"),
      `📎 Export Laporan Transaksi DaunPOS (${dayKey}) — ${rows.length - 1} baris.`
    );
    return jsonResponse({ ok: true });
  }

  return jsonResponse({ ok: true });
}

function renderAdminHtml() {
  return `<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width,initial-scale=1" />
<title>Admin Produk Digital — Asri Digital</title>
<style>
  body { font-family: system-ui, -apple-system, sans-serif; background: #f3f7f4; color: #111827; margin: 0; padding: 16px; }
  .wrap { max-width: 860px; margin: 0 auto; }
  .card { background: #fff; border: 1px solid #dce8de; border-radius: 14px; padding: 18px; margin-bottom: 16px; box-shadow: 0 2px 8px rgba(0,0,0,0.04); }
  h1 { margin: 0 0 4px; color: #1b5e20; font-size: 22px; }
  h2 { margin: 0 0 12px; font-size: 16px; color: #1f2937; }
  label { display: block; font-size: 12px; font-weight: 600; color: #374151; margin: 8px 0 4px; }
  input, textarea { width: 100%; box-sizing: border-box; padding: 9px 11px; border: 1px solid #cbd5e1; border-radius: 8px; font-size: 14px; }
  button { background: #2e7d32; color: #fff; border: 0; border-radius: 8px; padding: 10px 16px; font-weight: 700; cursor: pointer; font-size: 13px; }
  button.sec { background: #e8f5e9; color: #1b5e20; }
  button.del { background: #fee2e2; color: #b91c1c; }
  .row { display: flex; gap: 10px; flex-wrap: wrap; align-items: center; }
  .prod { border: 1px solid #e5e7eb; border-radius: 10px; padding: 12px; margin-bottom: 10px; background: #fafafa; }
  .badge { display: inline-block; font-size: 11px; padding: 2px 8px; border-radius: 99px; background: #dcfce7; color: #166534; font-weight: 700; }
  .muted { color: #6b7280; font-size: 12px; }
  #msg { padding: 10px 12px; border-radius: 8px; margin-bottom: 12px; display: none; font-size: 13px; font-weight: 600; }
</style>
</head>
<body>
<div class="wrap">
  <div class="card">
    <h1>Asri Digital — Auto-Delivery Hub</h1>
    <div class="muted">Kelola link produk digital (DaunPOS, Assalam TV, Clickweb, Ebook, dll.) yang dikirim otomatis via Mailketing saat transaksi lunas di DaunPOS.</div>
    <div style="margin-top:12px" class="row">
      <input id="apiKey" type="password" placeholder="Masukkan API Key Admin / Webhook" style="flex:1;min-width:220px" />
      <button onclick="loadAll()">Masuk & Muat Data</button>
    </div>
  </div>
  <div id="msg"></div>
  <div id="panel" style="display:none">
    <div class="card">
      <h2>Tambah / Edit Produk Digital</h2>
      <input type="hidden" id="pId" />
      <label>SKU / Kode Unik (contoh: daunpos-lifetime, assalam-tv, clickweb)</label>
      <input id="pSku" placeholder="daunpos-lifetime" />
      <label>Nama Produk (tampil di email klien)</label>
      <input id="pName" placeholder="DaunPOS — Lisensi Lifetime (APK Android)" />
      <label>Kata Kunci Pencocokan dari Nama Produk di Kasir (pisahkan dengan koma)</label>
      <input id="pKeywords" placeholder="daunpos, kasir, lifetime" />
      <label>Link Download (Google Drive / Direct Link)</label>
      <input id="pUrl" placeholder="https://drive.google.com/file/d/..." />
      <label>Panduan Install / Catatan di Email (HTML singkat diperbolehkan)</label>
      <textarea id="pInst" rows="3" placeholder="Buka file APK dan izinkan install..."></textarea>
      <div class="row" style="margin-top:10px">
        <label style="display:flex;align-items:center;gap:6px;margin:0"><input type="checkbox" id="pProtect" checked style="width:auto" /> Bungkus dengan Signed Link (expired 48 jam)</label>
        <label style="display:flex;align-items:center;gap:6px;margin:0"><input type="checkbox" id="pDefault" style="width:auto" /> Jadikan Produk Default (fallback)</label>
      </div>
      <label>Kode Lisensi Otomatis (untuk aplikasi DaunPOS: kode dibuat & dikirim ke pembeli via email/WhatsApp)</label>
      <div class="row">
        <select id="pLicense" style="padding:9px;border-radius:8px;border:1px solid #cbd5e1"><option value="">Tidak ada</option><option>LIFETIME</option><option>PRO</option><option>PLUS</option></select>
        <input id="pLicenseMax" type="number" min="1" max="5" value="1" title="Maks. HP per kode" style="width:80px" />
        <span class="muted">maks. HP per kode</span>
      </div>
      <div class="row" style="margin-top:14px">
        <button onclick="saveProduct()">Simpan Produk</button>
        <button class="sec" onclick="resetForm()">Reset Form</button>
      </div>
    </div>

    <div class="card">
      <h2>Daftar Produk Digital</h2>
      <div id="productList"></div>
    </div>

    <div class="card">
      <h2>Tes Kirim Email Otomatis (Mailketing)</h2>
      <div class="row">
        <input id="testEmail" placeholder="email.tujuan@gmail.com" style="flex:1;min-width:200px" />
<input id="testPhone" placeholder="No. WA (08xx) opsional" style="flex:1;min-width:160px" />
        <input id="testSku" placeholder="SKU produk (mis. daunpos-lifetime)" style="flex:1;min-width:160px" value="daunpos-lifetime" />
        <button onclick="sendTest()">Kirim Tes</button>
      </div>
    </div>

    <div class="card">
      <h2>Log Pengiriman Terakhir</h2>
      <div id="logList" class="muted">Belum ada log.</div>
    </div>

    <div class="card">
      <h2>Lisensi APK DaunPOS</h2>
      <div class="muted">Buat kode untuk tiap pembeli. Kode terikat ke HP pertama yang mengaktifkannya. Pakai "Reset HP" bila pembeli ganti HP.</div>
      <div class="row" style="margin-top:10px">
        <input id="lName" placeholder="Nama pembeli" style="flex:2;min-width:160px" />
        <input id="lPhone" placeholder="No. WA pembeli" style="flex:1;min-width:130px" />
        <select id="lPlan" style="padding:9px;border-radius:8px;border:1px solid #cbd5e1"><option>LIFETIME</option><option>PRO</option><option>PLUS</option></select>
        <input id="lMax" type="number" min="1" max="5" value="1" title="Maks. HP" style="width:70px" />
        <button onclick="createLicense()">Buat Kode</button>
      </div>
      <div id="licenseList" style="margin-top:12px"></div>
    </div>
  </div>
</div>
<script>
async function loadLicenses() {
  const r = await fetch('/api/admin/licenses', { headers: headers() });
  if (!r.ok) return;
  const d = await r.json();
  const el = document.getElementById('licenseList');
  el.innerHTML = '';
  (d.licenses || []).forEach(function (l) {
    const div = document.createElement('div');
    div.className = 'prod';
    const devs = (l.devices || []).map(function (x) { return (x.model || 'HP') + ' (' + new Date(x.activatedAt).toLocaleDateString('id-ID') + ')'; }).join(', ') || 'belum diaktifkan';
    div.innerHTML = '<b></b> <span class="badge"></span><div class="muted"></div><div class="row" style="margin-top:8px"></div>';
    div.querySelector('b').textContent = l.code + ' - ' + l.name;
    div.querySelector('.badge').textContent = l.revoked ? 'NONAKTIF' : l.plan;
    div.querySelector('.muted').textContent = (l.phone || '-') + ' | HP: ' + devs + ' (' + (l.devices || []).length + '/' + l.maxDevices + ')';
    const row = div.querySelector('.row');
    const copy = document.createElement('button'); copy.className = 'sec'; copy.textContent = 'Salin Kode';
    copy.onclick = function () { navigator.clipboard.writeText(l.code); showMsg('Kode disalin: ' + l.code); };
    const reset = document.createElement('button'); reset.className = 'sec'; reset.textContent = 'Reset HP';
    reset.onclick = function () { licenseAction('/api/admin/licenses/reset', { code: l.code }); };
    const rev = document.createElement('button'); rev.className = 'del'; rev.textContent = l.revoked ? 'Aktifkan Lagi' : 'Nonaktifkan';
    rev.onclick = function () { licenseAction('/api/admin/licenses/revoke', { code: l.code, revoked: !l.revoked }); };
    row.append(copy, reset, rev);
    el.appendChild(div);
  });
}
async function createLicense() {
  const body = { name: document.getElementById('lName').value, phone: document.getElementById('lPhone').value, plan: document.getElementById('lPlan').value, max_devices: document.getElementById('lMax').value };
  const r = await fetch('/api/admin/licenses', { method: 'POST', headers: headers(), body: JSON.stringify(body) });
  const d = await r.json();
  if (r.ok) { showMsg('Kode lisensi dibuat: ' + d.license.code); document.getElementById('lName').value = ''; document.getElementById('lPhone').value = ''; loadLicenses(); }
  else showMsg('Gagal: ' + (d.error || r.status), false);
}
async function licenseAction(url, body) {
  const r = await fetch(url, { method: 'POST', headers: headers(), body: JSON.stringify(body) });
  const d = await r.json();
  showMsg(r.ok ? 'Lisensi diperbarui.' : 'Gagal: ' + (d.error || r.status), r.ok);
  loadLicenses();
}
</script>
<script>
let products = [];
const keyEl = document.getElementById('apiKey');
keyEl.value = localStorage.getItem('asri_delivery_key') || '';
if (keyEl.value) loadAll();

function showMsg(text, ok=true) {
  const m = document.getElementById('msg');
  m.style.display = 'block';
  m.style.background = ok ? '#dcfce7' : '#fee2e2';
  m.style.color = ok ? '#166534' : '#991b1b';
  m.textContent = text;
}
function headers() { return { 'Content-Type': 'application/json', 'X-API-Key': keyEl.value.trim() }; }
async function loadAll() {
  localStorage.setItem('asri_delivery_key', keyEl.value.trim());
  const r = await fetch('/api/admin/products', { headers: headers() });
  if (!r.ok) { showMsg('API Key salah atau gagal memuat.', false); return; }
  const data = await r.json();
  products = data.products || [];
  document.getElementById('panel').style.display = 'block';
  loadLicenses();
  renderProducts();
  const lr = await fetch('/api/admin/logs', { headers: headers() });
  if (lr.ok) renderLogs((await lr.json()).logs || []);
  showMsg('Terhubung! ' + products.length + ' produk dimuat.');
}
function renderProducts() {
  document.getElementById('productList').innerHTML = products.map((p, i) =>
    '<div class="prod"><div class="row" style="justify-content:space-between"><div><strong>' + p.name + '</strong> ' +
    (p.isDefault ? '<span class="badge">DEFAULT</span>' : '') +
    '<div class="muted">SKU: <code>' + p.sku + '</code> · Keywords: ' + (p.keywords||[]).join(', ') + '</div>' +
    '<div class="muted" style="word-break:break-all">URL: ' + p.downloadUrl + '</div></div>' +
    '<div class="row"><button class="sec" onclick="editProduct(' + i + ')">Edit</button><button class="del" onclick="deleteProduct(' + i + ')">Hapus</button></div></div></div>'
  ).join('');
}
function renderLogs(logs) {
  if (!logs.length) { document.getElementById('logList').textContent = 'Belum ada riwayat pengiriman.'; return; }
  document.getElementById('logList').innerHTML = logs.map(l =>
    '<div style="padding:6px 0;border-bottom:1px solid #eee"><b>' + l.recipient + '</b> · ' + (l.products||[]).join(', ') + ' · <span class="badge">' + (l.ok ? 'TERKIRIM' : ('GAGAL ' + (l.status||''))) + '</span>' + (l.error ? ' <span style="color:#b91c1c;font-size:12px">(' + l.error + ')</span>' : '') + ' <span class="muted">' + l.timestamp + '</span></div>'
  ).join('');
}
function editProduct(i) {
  const p = products[i];
  document.getElementById('pId').value = p.id;
  document.getElementById('pSku').value = p.sku;
  document.getElementById('pName').value = p.name;
  document.getElementById('pKeywords').value = (p.keywords||[]).join(', ');
  document.getElementById('pUrl').value = p.downloadUrl;
  document.getElementById('pInst').value = p.instructions || '';
  document.getElementById('pProtect').checked = p.protectLink !== false;
  document.getElementById('pDefault').checked = Boolean(p.isDefault);
  document.getElementById('pLicense').value = p.licensePlan || '';
  document.getElementById('pLicenseMax').value = p.licenseMaxDevices || 1;
  window.scrollTo({ top: 0, behavior: 'smooth' });
}
function resetForm() {
  ['pId','pSku','pName','pKeywords','pUrl','pInst'].forEach(id => document.getElementById(id).value = '');
  document.getElementById('pProtect').checked = true;
  document.getElementById('pDefault').checked = false;
  document.getElementById('pLicense').value = '';
  document.getElementById('pLicenseMax').value = 1;
}
async function saveProduct() {
  const sku = document.getElementById('pSku').value.trim();
  const id = document.getElementById('pId').value.trim() || sku || ('prod-' + Date.now());
  const item = {
    id, sku: sku || id,
    name: document.getElementById('pName').value.trim(),
    keywords: document.getElementById('pKeywords').value.split(',').map(s=>s.trim()).filter(Boolean),
    downloadUrl: document.getElementById('pUrl').value.trim(),
    instructions: document.getElementById('pInst').value.trim(),
    protectLink: document.getElementById('pProtect').checked,
    isDefault: document.getElementById('pDefault').checked,
    licensePlan: document.getElementById('pLicense').value,
    licenseMaxDevices: parseInt(document.getElementById('pLicenseMax').value, 10) || 1
  };
  if (!item.name || !item.downloadUrl) { showMsg('Nama produk dan Link Download wajib diisi.', false); return; }
  if (item.isDefault) products.forEach(p => p.isDefault = false);
  const idx = products.findIndex(p => p.id === id);
  if (idx >= 0) products[idx] = item; else products.push(item);
  const r = await fetch('/api/admin/products', { method: 'PUT', headers: headers(), body: JSON.stringify({ products }) });
  if (r.ok) { renderProducts(); resetForm(); showMsg('Produk berhasil disimpan!'); }
  else showMsg('Gagal menyimpan produk.', false);
}
async function deleteProduct(i) {
  if (!confirm('Hapus produk ' + products[i].name + '?')) return;
  products.splice(i, 1);
  const r = await fetch('/api/admin/products', { method: 'PUT', headers: headers(), body: JSON.stringify({ products }) });
  if (r.ok) { renderProducts(); showMsg('Produk dihapus.'); }
}
async function sendTest() {
  const email = document.getElementById('testEmail').value.trim();
  const phone = document.getElementById('testPhone').value.trim();
  const sku = document.getElementById('testSku').value.trim();
  if (!email && !phone) { showMsg('Masukkan email atau No. WA tujuan tes.', false); return; }
  const channels = [];
  if (email) channels.push('email');
  if (phone) channels.push('whatsapp');
  showMsg('Mengirim tes (' + channels.join(' + ') + ')...');
  const r = await fetch('/api/fulfill', {
    method: 'POST', headers: headers(),
    body: JSON.stringify({ order_id: 'TEST-' + Date.now(), customer_email: email, customer_phone: phone, channels, customer_name: 'Tes Klien', amount: 300000, items: [{ sku, name: sku, qty: 1 }] })
  });
  const d = await r.json();
  showMsg((r.ok ? 'Tes terkirim! ' : 'Gagal: ' + (d.error || r.status) + ' ') + JSON.stringify(d.channels || {}), r.ok);
  loadAll();
}
</script>
</body>
</html>`;
}

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    const path = url.pathname;

    if (request.method === "OPTIONS") {
      return jsonResponse({ ok: true });
    }

    if (path === "/" || path === "/health") {
      const wa = waConfig(env);
      return jsonResponse({
        service: "asridigital-delivery-worker",
        status: "ok",
        admin: `${url.origin}/admin`,
        webhook: `${url.origin}/api/fulfill`,
        email: { configured: Boolean(env.MAILKETING_API_TOKEN) },
        whatsapp: { configured: waConfigured(env), template: wa.template, language: wa.lang }
      });
    }

    // Upload file produk digital dari DaunPOS (Pengaturan Produk > Produk Digital)
    if (path === "/api/files" && request.method === "POST") {
      return handleFileUpload(request, env, url);
    }

    if (path.startsWith("/file/") && request.method === "GET") {
      return handleFileDownload(env, path);
    }

    // Kirim hasil pekerjaan Jasa (link Google Drive) ke WhatsApp / email pelanggan
    if (path === "/api/service-result" && request.method === "POST") {
      return handleServiceResult(request, env);
    }

    // Lisensi APK DaunPOS (aktivasi per perangkat)
    if ((path === "/api/license/activate" || path === "/api/license/refresh") && request.method === "POST") {
      return handleLicenseActivate(request, env);
    }
    if (path.startsWith("/api/admin/licenses")) {
      return handleAdminLicenses(request, env, path);
    }

    if (path === "/admin") {
      return htmlResponse(renderAdminHtml());
    }

    // Telegram Bot 2-Arah Webhook (@daunpos_bot)
    if (path === "/telegram/webhook" && request.method === "POST") {
      return handleTelegramWebhook(request, env);
    }

    // Pairing DaunPOS workspace <-> Telegram Owner via Kode 6 Digit
    if (path === "/api/telegram/pair" && request.method === "POST") {
      let body;
      try {
        body = await request.json();
      } catch {
        return jsonResponse({ ok: false, error: "JSON tidak valid" }, 400);
      }
      const code = String(body.pairing_code || "").replace(/\D/g, "").trim();
      const businessId = String(body.business_id || "default").trim();
      const storeName = String(body.store_name || "Toko DaunPOS").trim();
      if (code.length !== 6) {
        return jsonResponse({ ok: false, error: "Kode pairing harus 6 digit dari @daunpos_bot" }, 400);
      }
      const rawPair = await env.DELIVERY_KV.get(`tg_pair_${code}`);
      if (!rawPair) {
        return jsonResponse({ ok: false, error: "Kode pairing salah atau sudah kedaluwarsa (15 menit). Ketik /kode lagi di @daunpos_bot." }, 404);
      }
      const pairInfo = JSON.parse(rawPair);
      await env.DELIVERY_KV.delete(`tg_pair_${code}`);

      const syncToken = `tg_${crypto.randomUUID().replace(/-/g, "")}`;
      const record = {
        syncToken,
        chatId: pairInfo.chatId,
        chatTitle: pairInfo.chatTitle || "Owner",
        businessId,
        storeName,
        pairedAt: Date.now()
      };
      await env.DELIVERY_KV.put(`tg_token_${syncToken}`, JSON.stringify(record));

      const bindings = (await loadChatBindings(env, pairInfo.chatId)).filter((b) => b.businessId !== businessId);
      bindings.push({ syncToken, businessId, storeName, pairedAt: record.pairedAt });
      await saveChatBindings(env, pairInfo.chatId, bindings);

      await tgCall(env, "sendMessage", {
        chat_id: pairInfo.chatId,
        parse_mode: "HTML",
        text: `✅ <b>Berhasil Terhubung!</b>\n\nToko <b>${storeName}</b> sekarang tersambung ke Telegram Anda.\nNotifikasi transaksi & anti-fraud akan masuk otomatis. Ketik /hari_ini kapan saja untuk tarik laporan.`
      });

      return jsonResponse({
        ok: true,
        sync_token: syncToken,
        chat_title: record.chatTitle,
        store_name: storeName
      });
    }

    // Push transaksi / void / anti-fraud dari DaunPOS ke Cloudflare KV + Telegram Owner
    if (path === "/api/telegram/sync" && request.method === "POST") {
      const syncToken = (request.headers.get("X-Sync-Token") || request.headers.get("x-sync-token") || "").trim();
      if (!syncToken) return jsonResponse({ ok: false, error: "X-Sync-Token wajib diisi" }, 401);

      const rawToken = await env.DELIVERY_KV.get(`tg_token_${syncToken}`);
      if (!rawToken) return jsonResponse({ ok: false, error: "Token sinkronisasi tidak valid atau sudah diputus" }, 401);
      const tokenInfo = JSON.parse(rawToken);

      let body;
      try {
        body = await request.json();
      } catch {
        return jsonResponse({ ok: false, error: "Body JSON tidak valid" }, 400);
      }

      const eventType = String(body.type || "SALE").toUpperCase();
      const storeName = String(body.store_name || tokenInfo.storeName || "Toko DaunPOS");

      if (eventType === "SALE") {
        const sale = {
          orderId: String(body.order_id || ""),
          amount: Number(body.amount || 0),
          paymentMethod: String(body.payment_method || "Tunai"),
          status: "PAID",
          customerName: String(body.customer_name || ""),
          cashierName: String(body.cashier_name || "Kasir"),
          items: Array.isArray(body.items) ? body.items : [],
          timestamp: Number(body.timestamp || Date.now())
        };
        const sales = await loadBizSales(env, syncToken);
        const existingIdx = sales.findIndex((s) => s.orderId && s.orderId === sale.orderId);
        if (existingIdx >= 0) sales[existingIdx] = sale; else sales.unshift(sale);
        await env.DELIVERY_KV.put(`tg_sales_${syncToken}`, JSON.stringify(sales.slice(0, 1000)));

        const itemLines = sale.items.slice(0, 6).map((i) => `  • ${i.name} x${i.qty}`).join("\n");
        await tgCall(env, "sendMessage", {
          chat_id: tokenInfo.chatId,
          parse_mode: "HTML",
          text:
            `💰 <b>Transaksi Baru — ${storeName}</b>\n` +
            `Nota: <code>${sale.orderId}</code>\n` +
            `Total: <b>${formatRp(sale.amount)}</b> (${sale.paymentMethod})\n` +
            `Kasir: ${sale.cashierName}` +
            (sale.customerName ? ` · Pelanggan: ${sale.customerName}` : "") +
            (itemLines ? `\n${itemLines}` : "")
        });
        return jsonResponse({ ok: true, type: "SALE" });
      }

      if (eventType === "VOID" || eventType === "AUDIT") {
        const orderId = String(body.order_id || "");
        if (eventType === "VOID" && orderId) {
          const sales = await loadBizSales(env, syncToken);
          const idx = sales.findIndex((s) => s.orderId === orderId);
          if (idx >= 0) {
            sales[idx].status = "CANCELLED";
            await env.DELIVERY_KV.put(`tg_sales_${syncToken}`, JSON.stringify(sales));
          }
        }
        const audit = {
          action: eventType,
          summary: String(body.summary || (eventType === "VOID" ? `Pembatalan nota ${orderId}` : "Aktivitas Anti-Fraud")),
          detail: String(body.detail || body.reason || ""),
          amount: Number(body.amount || 0),
          cashierName: String(body.cashier_name || "Kasir"),
          timestamp: Number(body.timestamp || Date.now())
        };
        const audits = await loadBizAudits(env, syncToken);
        audits.unshift(audit);
        await env.DELIVERY_KV.put(`tg_audit_${syncToken}`, JSON.stringify(audits.slice(0, 200)));

        await tgCall(env, "sendMessage", {
          chat_id: tokenInfo.chatId,
          parse_mode: "HTML",
          text:
            `🚨 <b>PERINGATAN ${eventType} — ${storeName}</b>\n` +
            `<b>${audit.summary}</b>` +
            (audit.amount ? `\nNominal: <b>${formatRp(audit.amount)}</b>` : "") +
            (audit.detail ? `\nKeterangan: <i>${audit.detail}</i>` : "") +
            `\nPelaku: ${audit.cashierName}`
        });
        return jsonResponse({ ok: true, type: eventType });
      }

      return jsonResponse({ ok: true });
    }

    // Signed download redirect endpoint
    if (path.startsWith("/get/")) {
      const token = decodeURIComponent(path.slice(5));
      const verified = await verifyToken(token, env.SIGNING_SECRET || env.WEBHOOK_API_KEY);
      if (!verified) {
        return htmlResponse("<h2>Link download tidak valid.</h2><p>Hubungi halo@asridigital.com untuk bantuan.</p>", 403);
      }
      if (verified.expired) {
        return htmlResponse("<h2>Link download sudah kedaluwarsa (48 jam).</h2><p>Silakan hubungi halo@asridigital.com dengan menyertakan nomor pesanan Anda.</p>", 410);
      }
      const target = normalizeDownloadUrl(verified.payload.url);
      return Response.redirect(target, 302);
    }

    // Admin APIs
    if (path === "/api/admin/products") {
      if (!isAuthorized(request, env)) return jsonResponse({ error: "Unauthorized" }, 401);
      if (request.method === "GET") {
        const products = await loadProducts(env);
        return jsonResponse({ products });
      }
      if (request.method === "PUT") {
        const body = await request.json();
        if (!Array.isArray(body.products)) return jsonResponse({ error: "products must be array" }, 400);
        await env.DELIVERY_KV.put("products_v1", JSON.stringify(body.products));
        return jsonResponse({ ok: true, count: body.products.length });
      }
    }

    if (path === "/api/admin/logs") {
      if (!isAuthorized(request, env)) return jsonResponse({ error: "Unauthorized" }, 401);
      const raw = await env.DELIVERY_KV.get("logs_v1");
      return jsonResponse({ logs: raw ? JSON.parse(raw) : [] });
    }

    // BYOK Webhook Fulfillment Endpoint (dipanggil oleh DaunPOS saat transaksi lunas)
    if (path === "/api/fulfill" && request.method === "POST") {
      if (!isAuthorized(request, env)) {
        return jsonResponse({ error: "Unauthorized: X-API-Key tidak cocok" }, 401);
      }
      let body;
      try {
        body = await request.json();
      } catch {
        return jsonResponse({ error: "Body JSON tidak valid" }, 400);
      }

      const recipient = String(body.customer_email || body.email || "").trim();
      const waTo = normalizeWaNumber(body.customer_phone || body.phone || "");
      const requested = Array.isArray(body.channels) && body.channels.length
        ? body.channels.map((c) => String(c).toLowerCase())
        : ["email"];
      const wantEmail = requested.includes("email") && recipient.includes("@");
      const wantWa = requested.includes("whatsapp") && Boolean(waTo);
      if (!wantEmail && !wantWa) {
        return jsonResponse({ error: "Isi customer_email yang valid atau customer_phone (WhatsApp) beserta channels" }, 400);
      }

      // Produk digital yang disimpan di aplikasi (digital_url) diprioritaskan; jika tidak ada,
      // pakai katalog produk digital di admin worker (KV) seperti sebelumnya.
      const appDigitalItems = (Array.isArray(body.items) ? body.items : [])
        .filter((i) => /^https?:\/\//i.test(String(i?.digital_url || "")))
        .map((i) => ({
          id: String(i.sku || i.name || "produk"),
          name: String(i.name || "Produk Digital"),
          downloadUrl: String(i.digital_url),
          fileName: String(i.digital_filename || ""),
          instructions: "",
          protectLink: true
        }));
      const kvProducts = await loadProducts(env);
      const matched = appDigitalItems.length ? appDigitalItems : matchProductsForOrder(kvProducts, body.items || []);
      // Kode lisensi otomatis hanya untuk produk ber-licensePlan yang cocok eksplisit dengan item pesanan.
      const licenseGrants = await issueLicensesForOrder(env, kvProducts, body);
      for (const grant of licenseGrants) {
        if (!matched.some((m) => m.id === grant.productId)) {
          const prod = kvProducts.find((p) => p.id === grant.productId);
          if (prod) matched.push(prod);
        }
      }
      if (matched.length === 0) {
        return jsonResponse({ error: "Belum ada produk digital terdaftar di admin" }, 404);
      }

      const exp = Date.now() + 48 * 60 * 60 * 1000; // 48 jam
      const deliveredItems = [];
      for (const prod of matched) {
        let finalLink = normalizeDownloadUrl(prod.downloadUrl);
        if (prod.protectLink !== false) {
          const tok = await signToken({ url: prod.downloadUrl, id: prod.id, exp }, env.SIGNING_SECRET || env.WEBHOOK_API_KEY);
          finalLink = `${url.origin}/get/${tok}`;
        }
        deliveredItems.push({
          id: prod.id,
          name: prod.name,
          link: finalLink,
          downloadUrl: prod.downloadUrl,
          fileName: prod.fileName || "",
          instructions: prod.instructions || "",
          licenseCodes: licenseGrants.find((g) => g.productId === prod.id)?.codes || []
        });
      }

      const customerName = body.customer_name || body.name || "Pelanggan";
      const channels = {};

      if (wantEmail) {
        const subject = deliveredItems.length === 1
          ? `Link Download ${deliveredItems[0].name} — Asri Digital`
          : `Link Download Pesanan Anda (${body.order_id || "Asri Digital"})`;
        const htmlContent = buildEmailHtml({
          customerName,
          orderId: body.order_id || "",
          amount: body.amount || 0,
          deliveredItems
        });
        const mkResult = await sendViaMailketing(env, { recipient, subject, htmlContent });
        channels.email = {
          ok: mkResult.ok,
          to: recipient,
          error: mkResult.ok ? null : (mkResult.response?.message || mkResult.response?.raw || `HTTP ${mkResult.status}`)
        };
      }

      if (wantWa) {
        channels.whatsapp = await sendDigitalItemsViaWhatsApp(env, url.origin, {
          to: waTo,
          customerName,
          storeName: body.store_name || env.MAIL_FROM_NAME || "Asri Digital",
          items: deliveredItems
        });
      }

      const anyOk = Object.values(channels).some((c) => c.ok);
      await appendLog(env, {
        orderId: body.order_id || "",
        recipient: [wantEmail ? recipient : null, wantWa ? `wa:${waTo}` : null].filter(Boolean).join(", "),
        products: deliveredItems.map((d) => d.licenseCodes?.length ? `${d.name} [${d.licenseCodes.join(", ")}]` : d.name),
        ok: anyOk,
        status: anyOk ? 200 : 502,
        error: Object.entries(channels)
          .filter(([, c]) => !c.ok)
          .map(([k, c]) => `${k}: ${c.error}`)
          .join(" | ") || null
      });

      return jsonResponse({
        ok: anyOk,
        error: anyOk ? undefined : "Semua channel pengiriman gagal",
        recipient,
        delivered: deliveredItems.map((d) => ({ id: d.id, name: d.name })),
        channels
      }, anyOk ? 200 : 502);
    }

    return jsonResponse({ error: "Not Found" }, 404);
  }
};