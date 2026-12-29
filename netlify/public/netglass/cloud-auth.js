(function () {
  "use strict";

  const TOKEN_KEY = "ng_api_token";

  async function checkAuth(tok) {
    const headers = {};
    if (tok) headers["X-NetGlass-Token"] = tok;
    try {
      const res = await fetch("/cgi-bin/netglass?action=auth_status", {
        cache: "no-store",
        headers,
      });
      if (!res.ok) return { auth_required: false, authenticated: true };
      return await res.json();
    } catch {
      return { auth_required: false, authenticated: true };
    }
  }

  function buildGateModal() {
    if (document.getElementById("ng-cloud-gate")) return;
    const isEn = (localStorage.getItem("ng_lang") || "ar") === "en";
    const wrap = document.createElement("div");
    wrap.id = "ng-cloud-gate";
    wrap.style.cssText =
      "position:fixed;inset:0;z-index:9999;background:rgba(6,8,14,0.92);backdrop-filter:blur(14px);display:flex;align-items:center;justify-content:center;padding:20px;";

    wrap.innerHTML = `
      <div style="width:100%;max-width:380px;background:#111827;border:1px solid rgba(125,211,252,0.22);border-radius:20px;padding:24px;color:#e5eefb;box-shadow:0 24px 64px rgba(0,0,0,0.6);font-family:system-ui,-apple-system,sans-serif;">
        <div style="display:flex;align-items:center;gap:12px;margin-bottom:14px;">
          <img src="/netglass/icon.svg" alt="NetGlass" style="width:38px;height:38px;border-radius:10px;">
          <div>
            <div style="font-size:18px;font-weight:700;">NetGlass Cloud</div>
            <div style="font-size:12px;color:#94a3b8;">${isEn ? "On-Demand Remote Access" : "الوصول عن بُعد (مزامنة عند الطلب)"}</div>
          </div>
        </div>
        <p style="font-size:13px;line-height:1.6;color:#cbd5e1;margin:0 0 14px;">
          ${
            isEn
              ? "Enter your NetGlass API Token to unlock the remote dashboard. Your router wakes automatically within seconds."
              : "أدخل رمز الحماية (API Token) لفتح لوحة التحكم عن بُعد. سيستيقظ الراوتر تلقائياً خلال ثوانٍ."
          }
        </p>
        <form id="ng-cloud-form">
          <input id="ng-cloud-tok-input" type="password" autocomplete="current-password"
            placeholder="${isEn ? "API Token..." : "رمز الحماية..."}"
            style="width:100%;box-sizing:border-box;padding:12px 14px;border-radius:12px;border:1px solid rgba(148,163,184,0.3);background:#0b1120;color:#fff;font-size:14px;outline:none;margin-bottom:10px;">
          <div id="ng-cloud-err" style="display:none;color:#f87171;font-size:12px;margin-bottom:10px;"></div>
          <button id="ng-cloud-submit" type="submit"
            style="width:100%;padding:12px;border:none;border-radius:12px;background:linear-gradient(135deg,#0284c7,#6366f1);color:#fff;font-size:14px;font-weight:700;cursor:pointer;">
            ${isEn ? "Unlock Dashboard" : "دخول إلى NetGlass"}
          </button>
        </form>
      </div>
    `;
    document.body.appendChild(wrap);

    const form = document.getElementById("ng-cloud-form");
    const input = document.getElementById("ng-cloud-tok-input");
    const err = document.getElementById("ng-cloud-err");
    const btn = document.getElementById("ng-cloud-submit");

    input.focus();

    form.addEventListener("submit", async function (e) {
      e.preventDefault();
      const val = (input.value || "").trim();
      if (val.length < 8) {
        err.textContent = isEn ? "Token must be at least 8 characters." : "الرمز يجب أن يكون 8 أحرف على الأقل.";
        err.style.display = "block";
        return;
      }
      err.style.display = "none";
      btn.disabled = true;
      btn.textContent = isEn ? "Verifying..." : "جاري التحقق...";
      const status = await checkAuth(val);
      if (status && status.authenticated) {
        localStorage.setItem(TOKEN_KEY, val);
        window.location.reload();
      } else {
        btn.disabled = false;
        btn.textContent = isEn ? "Unlock Dashboard" : "دخول إلى NetGlass";
        err.textContent = isEn ? "Invalid API Token." : "رمز الحماية غير صحيح.";
        err.style.display = "block";
      }
    });
  }

  document.addEventListener("DOMContentLoaded", async function () {
    const saved = (localStorage.getItem(TOKEN_KEY) || "").trim();
    const status = await checkAuth(saved);
    if (status && status.auth_required && !status.authenticated) {
      buildGateModal();
    }
  });
})();
