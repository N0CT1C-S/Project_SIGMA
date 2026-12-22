import React, { useState, useEffect, useRef } from "react";
import { X, Mail, Lock, User, Loader2, ArrowRight } from "lucide-react";
import { apiAuthEmail, apiAuthGoogle } from "./api";

const GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID || "";

export default function AuthModal({ isOpen, onClose, onSuccess }) {
  const [mode, setMode] = useState("login");
  const [googleFallbackOpen, setGoogleFallbackOpen] = useState(false);
  const [googleEmail, setGoogleEmail] = useState("");
  const [googleName, setGoogleName] = useState("");

  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [username, setUsername] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const googleBtnRef = useRef(null);

  useEffect(() => {
    if (!isOpen || !GOOGLE_CLIENT_ID) return;
    const initGsi = () => {
      if (!window.google?.accounts?.id || !googleBtnRef.current) return;
      window.google.accounts.id.initialize({
        client_id: GOOGLE_CLIENT_ID,
        callback: async (resp) => {
          try {
            setLoading(true);
            setError("");
            const data = await apiAuthGoogle({ credential: resp.credential });
            if (data.user) {
              onSuccess(data.user);
              onClose();
            }
          } catch (err) {
            setError(err.message);
          } finally {
            setLoading(false);
          }
        },
      });
      window.google.accounts.id.renderButton(googleBtnRef.current, {
        theme: "filled_black",
        size: "large",
        shape: "pill",
        width: 340,
      });
    };

    if (window.google?.accounts?.id) {
      initGsi();
    } else {
      const script = document.createElement("script");
      script.src = "https://accounts.google.com/gsi/client";
      script.async = true;
      script.defer = true;
      script.onload = initGsi;
      document.body.appendChild(script);
    }
  }, [isOpen]);

  if (!isOpen) return null;

  const handleEmailSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      const data = await apiAuthEmail({ mode, email, password, username });
      if (data.user) {
        onSuccess(data.user);
        onClose();
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLocalSubmit = async (e) => {
    e.preventDefault();
    setError("");
    setLoading(true);
    try {
      const data = await apiAuthGoogle({
        email: googleEmail,
        name: googleName || googleEmail.split("@")[0],
      });
      if (data.user) {
        onSuccess(data.user);
        onClose();
      }
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/80 backdrop-blur-xl flex items-center justify-center p-4">
      <div className="w-full max-w-md rounded-3xl bg-[#141419] border border-white/15 p-6 sm:p-7 shadow-2xl space-y-5 relative">
        <button
          onClick={onClose}
          className="absolute top-4 right-4 p-2 rounded-full bg-white/10 hover:bg-white/20 text-zinc-300 hover:text-white cursor-pointer"
        >
          <X className="w-4 h-4" />
        </button>

        <div>
          <h2 className="text-xl font-extrabold text-white tracking-tight">
            {mode === "login" ? "Masuk ke Σ-Music" : "Daftar Akun Σ-Music"}
          </h2>
          <p className="text-xs text-zinc-400 mt-1">
            Simpan riwayat, XP, streak, dan Σ-Music Wrapped di akunmu.
          </p>
        </div>

        {error && (
          <div className="px-3.5 py-2.5 rounded-2xl bg-rose-500/15 border border-rose-500/30 text-xs text-rose-300">
            {error}
          </div>
        )}

        {/* Tombol Login Google */}
        {GOOGLE_CLIENT_ID ? (
          <div ref={googleBtnRef} className="flex justify-center" />
        ) : !googleFallbackOpen ? (
          <button
            type="button"
            onClick={() => setGoogleFallbackOpen(true)}
            className="w-full py-2.5 px-4 rounded-2xl bg-white text-black font-bold text-sm hover:bg-zinc-200 transition flex items-center justify-center gap-2.5 cursor-pointer shadow"
          >
            <svg className="w-4 h-4" viewBox="0 0 24 24">
              <path fill="#4285F4" d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17Z" />
              <path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.11-6.72-4.96H1.29v3.14C3.26 21.3 7.31 24 12 24Z" />
              <path fill="#FBBC05" d="M5.28 14.24c-.24-.72-.38-1.49-.38-2.24s.14-1.52.38-2.24V6.62H1.29C.47 8.24 0 10.06 0 12s.47 3.76 1.29 5.38l3.99-3.14Z" />
              <path fill="#EA4335" d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.31 0 3.26 2.7 1.29 6.62l3.99 3.14c.95-2.85 3.6-4.96 6.72-4.96Z" />
            </svg>
            <span>Lanjutkan dengan Google</span>
          </button>
        ) : (
          <form onSubmit={handleGoogleLocalSubmit} className="p-3.5 rounded-2xl bg-white/[0.06] border border-white/15 space-y-2.5">
            <p className="text-[11px] font-semibold text-zinc-300">Masukkan Akun Google Kamu</p>
            <input
              type="email"
              required
              value={googleEmail}
              onChange={(e) => setGoogleEmail(e.target.value)}
              placeholder="nama@gmail.com"
              className="w-full px-3.5 py-2 rounded-xl bg-black/40 border border-white/15 text-xs text-white focus:outline-none"
            />
            <input
              type="text"
              value={googleName}
              onChange={(e) => setGoogleName(e.target.value)}
              placeholder="Nama Tampilan (opsional)"
              className="w-full px-3.5 py-2 rounded-xl bg-black/40 border border-white/15 text-xs text-white focus:outline-none"
            />
            <div className="flex gap-2">
              <button
                type="submit"
                disabled={loading}
                className="flex-1 py-2 rounded-xl bg-white text-black text-xs font-bold hover:bg-zinc-200 cursor-pointer"
              >
                {loading ? "Menghubungkan..." : "Masuk dengan Google"}
              </button>
              <button
                type="button"
                onClick={() => setGoogleFallbackOpen(false)}
                className="px-3 py-2 rounded-xl bg-white/10 text-xs text-zinc-300 cursor-pointer"
              >
                Batal
              </button>
            </div>
          </form>
        )}

        <div className="flex items-center gap-3 text-[11px] text-zinc-500">
          <div className="h-px bg-white/10 flex-1" />
          <span>atau gunakan Email</span>
          <div className="h-px bg-white/10 flex-1" />
        </div>

        {/* Form Login / Register Email */}
        <form onSubmit={handleEmailSubmit} className="space-y-3">
          {mode === "register" && (
            <div className="relative">
              <User className="w-4 h-4 text-zinc-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={username}
                onChange={(e) => setUsername(e.target.value)}
                placeholder="Username tampilan (mis. Sabil)"
                className="w-full pl-10 pr-4 py-2.5 rounded-2xl bg-white/[0.07] border border-white/15 text-sm text-white placeholder:text-zinc-500 focus:outline-none"
              />
            </div>
          )}
          <div className="relative">
            <Mail className="w-4 h-4 text-zinc-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="Alamat Email..."
              className="w-full pl-10 pr-4 py-2.5 rounded-2xl bg-white/[0.07] border border-white/15 text-sm text-white placeholder:text-zinc-500 focus:outline-none"
            />
          </div>
          <div className="relative">
            <Lock className="w-4 h-4 text-zinc-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="Kata Sandi..."
              className="w-full pl-10 pr-4 py-2.5 rounded-2xl bg-white/[0.07] border border-white/15 text-sm text-white placeholder:text-zinc-500 focus:outline-none"
            />
          </div>

          <button
            type="submit"
            disabled={loading}
            className="w-full py-2.5 rounded-2xl bg-white/15 hover:bg-white hover:text-black text-white font-bold text-sm transition flex items-center justify-center gap-2 cursor-pointer"
          >
            {loading ? <Loader2 className="w-4 h-4 animate-spin" /> : <ArrowRight className="w-4 h-4" />}
            <span>{mode === "login" ? "Masuk dengan Email" : "Buat Akun Baru"}</span>
          </button>
        </form>

        <p className="text-center text-xs text-zinc-400">
          {mode === "login" ? "Belum punya akun? " : "Sudah punya akun? "}
          <button
            type="button"
            onClick={() => {
              setMode(mode === "login" ? "register" : "login");
              setError("");
            }}
            className="text-white font-semibold underline cursor-pointer"
          >
            {mode === "login" ? "Daftar sekarang" : "Masuk di sini"}
          </button>
        </p>
      </div>
    </div>
  );
}
