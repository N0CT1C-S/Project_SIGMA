// Arahkan semua request /api/* ke VPS saat berjalan di aplikasi Capacitor mobile
if (typeof window !== "undefined" && typeof window.fetch === "function") {
  const _origFetch = window.fetch.bind(window);
  const _vpsBase = "https://sigamamusic.duckdns.org";
  window.fetch = (input, init) => {
    try {
      const isCap =
        window.Capacitor?.isNativePlatform?.() ||
        window.location.protocol === "capacitor:" ||
        (window.location.hostname === "localhost" && !window.location.port);
      if (isCap) {
        if (typeof input === "string" && input.startsWith("/api/")) {
          input = _vpsBase + input;
        } else if (input && typeof input.url === "string") {
          const u = new URL(input.url, window.location.origin);
          if (u.pathname.startsWith("/api/") && u.origin !== _vpsBase) {
            input = new Request(_vpsBase + u.pathname + u.search, input);
          }
        }
      }
    } catch (_) {}
    return _origFetch(input, init);
  };
}


window.addEventListener("error", (e) => {
  document.body.innerHTML = `<div style="background:#111;color:#ff6b6b;padding:24px;font-family:monospace;white-space:pre-wrap;"><b>RUNTIME ERROR:</b>\n${e.message}\n${e.filename}:${e.lineno}\n${e.error?.stack || ""}</div>`;
});
window.addEventListener("unhandledrejection", (e) => {
  document.body.innerHTML = `<div style="background:#111;color:#ff6b6b;padding:24px;font-family:monospace;white-space:pre-wrap;"><b>PROMISE ERROR:</b>\n${e.reason?.stack || e.reason}</div>`;
});

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
