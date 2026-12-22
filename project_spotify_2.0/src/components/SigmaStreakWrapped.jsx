import { useEffect, useRef, useState } from "react";

const DAYS = ["Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"];
const FALLBACK =
  "data:image/svg+xml;utf8," +
  encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="400" height="400"><rect width="400" height="400" fill="#18181b"/><circle cx="200" cy="200" r="130" fill="#27272a"/><circle cx="200" cy="200" r="56" fill="#09090b"/></svg>'
  );

function getTier(d, bestStreak = 1) {
  if (d <= 0)
    return { level: 0, tag: "PADAM", nextAt: 1, rim: "#475569", body: "#1e293b", core: "0", accent: "#64748b", pill: "linear-gradient(90deg,#1e293b,#334155)", btnBg: "#27272a", btnTxt: "#cbd5e1", btnShadow: "0 4px 0 #09090b", glow: "none", msg: "Streak belum jalan. Putar 1 lagu buat nyalain API SUKI." };
  if (d < 7)
    return { level: 1, tag: "API SUKI", nextAt: 7, rim: "#fdba74", body: "#ea580c", core: ".6", accent: "#fb923c", pill: "linear-gradient(90deg,#f97316,#ea580c)", btnBg: "linear-gradient(90deg,#fb923c,#ea580c)", btnTxt: "#09090b", btnShadow: "0 4px 0 #9a3412", glow: "drop-shadow(0 0 14px rgba(251,146,60,.45))", msg: `Tier 1 aktif! Lanjut ke ${7 - d} hari lagi buat naik ke API MEWING.` };
  if (d < 21)
    return { level: 2, tag: "API MEWING", nextAt: 21, rim: "#fde047", body: "#f97316", core: ".8", accent: "#f97316", pill: "linear-gradient(90deg,#fbbf24,#f97316,#dc2626)", btnBg: "linear-gradient(90deg,#fbbf24,#f97316,#dc2626)", btnTxt: "#09090b", btnShadow: "0 4px 0 #991b1b", glow: "drop-shadow(0 0 18px rgba(249,115,22,.55))", msg: `Konsisten! ${21 - d} hari lagi menuju Tier 3 API SIGMA.` };
  if (d < 60)
    return { level: 3, tag: "API SIGMA", nextAt: 60, rim: "#fff7ed", body: "#dc2626", core: "1", accent: "#facc15", pill: "linear-gradient(90deg,#facc15,#f97316,#b91c1c)", btnBg: "linear-gradient(90deg,#facc15,#f97316,#b91c1c)", btnTxt: "#09090b", btnShadow: "0 4px 0 #7f1d1d", glow: "drop-shadow(0 0 22px rgba(250,204,21,.6))", msg: `Api membara! ${60 - d} hari lagi buat buka API AURA +++.` };
  return { level: 4, tag: "API AURA +++", nextAt: 60, rim: "#ffffff", body: "#ea580c", core: "1", accent: "#fb923c", pill: "linear-gradient(90deg,#fde047,#f97316,#a855f7)", btnBg: "linear-gradient(90deg,#fde047,#f97316,#a855f7)", btnTxt: "#09090b", btnShadow: "0 4px 0 #7c2d12", glow: "drop-shadow(0 0 26px rgba(249,115,22,.72))", msg: `Tier maksimal API AURA +++! Rekor terbaik: ${Math.max(d, bestStreak)} hari.` };
}

export default function SigmaStreakWrapped({ username = "", onPlayTrack }) {
  const [stats, setStats] = useState({
    streakDays: 1, bestStreak: 1, last7Days: [false, false, false, false, false, false, true],
    totalMinutes: 0, totalPlays: 0, topTrack: "Belum ada lagu teratas", topArtist: "Σ-Music",
    topAlbum: "", topVibe: "Sigma Listener", topCoverUrl: "", topTracks: [],
  });
  const [open, setOpen] = useState(false);
  const [slideIdx, setSlideIdx] = useState(0);
  const [activeRankIdx, setActiveRankIdx] = useState(0);
  const touchStartX = useRef(0);
  const lastPlayedIdRef = useRef("");

  useEffect(() => {
    let active = true;
    const qs = username ? `?username=${encodeURIComponent(username)}` : "";
    fetch(`/api/wrapped-stats${qs}`, { credentials: "include" })
      .then((r) => { if (!r.ok) throw new Error("HTTP " + r.status); return r.json(); })
      .then((data) => {
        if (!active || !data) return;
        const top = data.top_track || {};
        setStats((prev) => ({
          ...prev,
          streakDays: Number(data.streak_days ?? data.streak ?? prev.streakDays),
          bestStreak: Number(data.best_streak ?? prev.bestStreak),
          last7Days: Array.isArray(data.last_7_days) ? data.last_7_days : prev.last7Days,
          totalMinutes: Number(data.total_minutes ?? prev.totalMinutes),
          totalPlays: Number(data.total_plays ?? prev.totalPlays),
          topTrack: top.title || data.top_track_title || prev.topTrack,
          topArtist: top.artist || data.top_artist || prev.topArtist,
          topAlbum: top.album || data.top_album || prev.topAlbum,
          topVibe: data.top_vibe || prev.topVibe,
          topCoverUrl: top.cover || top.cover_url || data.top_cover_url || prev.topCoverUrl,
          topTracks: Array.isArray(data.top_tracks) ? data.top_tracks : prev.topTracks,
        }));
      })
      .catch(() => {});
    return () => { active = false; };
  }, [username]);

  useEffect(() => {
    if (!open || !onPlayTrack || !stats.topTracks.length) return;
    const idx = slideIdx % stats.topTracks.length;
    setActiveRankIdx(idx);
    const track = stats.topTracks[idx];
    if (track && track.videoId && lastPlayedIdRef.current !== `${slideIdx}:${track.videoId}`) {
      lastPlayedIdRef.current = `${slideIdx}:${track.videoId}`;
      onPlayTrack(track, stats.topTracks);
    }
  }, [open, slideIdx, stats.topTracks, onPlayTrack]);

  const tier = getTier(stats.streakDays, stats.bestStreak);
  const currentPlaying = stats.topTracks[activeRankIdx] || stats.topTracks[0] || null;
  const cover = (currentPlaying?.cover || currentPlaying?.thumbnail || stats.topCoverUrl || "").trim() || FALLBACK;
  const best = Math.max(stats.streakDays, stats.bestStreak);
  const rank2 = stats.topTracks[1];
  const rank3 = stats.topTracks[2];

  const slides = [
    {
      k: "PERINGKAT #1 TERATAS",
      h: stats.topTrack,
      n: stats.topTracks[0]?.plays ? `${stats.topTracks[0].plays}x` : null,
      s: `${stats.topArtist} • Lagu paling sering menemani harimu di Σ-Music.`,
      showBadge: true,
    },
    {
      k: "TOP 10 LAGU KAMU",
      h: "10 Lagu Paling Sering Diputar",
      n: null,
      s: "Ketuk lagu mana saja untuk langsung memutar & mengganti latar.",
      isTop10: true,
    },
    {
      k: "TOTAL WAKTU DENGAR",
      h: "Waktu kamu bersama Σ-Music",
      n: `${stats.totalMinutes.toLocaleString("id-ID")} mnt`,
      s: `Dari ${stats.totalPlays.toLocaleString("id-ID")} sesi putar${rank2 ? ` • Runner-up: #2 ${rank2.title}` : ""}.`,
      showBadge: true,
    },
    {
      k: "ARTIS FAVORIT",
      h: stats.topArtist,
      n: null,
      s: `Mendominasi tangga lagu pribadimu${rank3 ? ` bersama #3 "${rank3.title}"` : ""}.`,
      showBadge: true,
    },
    {
      k: "STREAK & VIBE",
      h: stats.topVibe,
      n: `${best.toLocaleString("id-ID")} hari`,
      s: `Rekor terbaik (${getTier(best, stats.bestStreak).tag}).`,
      showBadge: true,
    },
  ];

  const today = new Date().getDay();
  const week = stats.last7Days.slice(0, 7);
  const currentSlide = slides[slideIdx] || slides[0];

  return (
    <div style={{ display: "grid", placeItems: "center", padding: "12px 16px" }}>
      <style>{`
        .ssw-card {
          width: min(400px, 100%);
          min-height: min(700px, 84vh);
          background: radial-gradient(circle at 50% 24%, rgba(255,255,255,.05), transparent 60%), #0d1317;
          border: 1px solid rgba(255,255,255,.12);
          border-radius: 26px;
          padding: 24px 20px 20px;
          display: flex;
          flex-direction: column;
          justify-content: space-between;
          gap: 18px;
          color: #f4f6f8;
          font-family: system-ui, -apple-system, sans-serif;
        }
        .ssw-hero {
          flex: 1;
          display: flex;
          flex-direction: column;
          align-items: center;
          justify-content: center;
          text-align: center;
          gap: 6px;
        }
        .ssw-hero-meta {
          display: flex;
          flex-direction: column;
          align-items: center;
          gap: 6px;
        }
        .ssw-side {
          width: 100%;
          display: flex;
          flex-direction: column;
          align-items: center;
          gap: 16px;
        }
        .ssw-week-box {
          width: 100%;
          max-width: 330px;
        }
        .ssw-msg {
          margin: 0;
          max-width: 295px;
          font-size: 13.5px;
          line-height: 1.45;
          color: #cbd5e1;
          text-align: center;
        }
        @media (min-width: 768px) {
          .ssw-card {
            width: min(880px, 100%);
            min-height: auto;
            flex-direction: row;
            align-items: center;
            justify-content: space-between;
            padding: 28px 34px;
            gap: 32px;
            background: radial-gradient(circle at 18% 50%, rgba(255,255,255,.06), transparent 55%), #0d1317;
          }
          .ssw-hero {
            flex-direction: row;
            justify-content: flex-start;
            text-align: left;
            gap: 22px;
          }
          .ssw-hero-meta {
            align-items: flex-start;
          }
          .ssw-side {
            width: min(390px, 48%);
            align-items: stretch;
            gap: 14px;
          }
          .ssw-week-box {
            max-width: none;
          }
          .ssw-msg {
            max-width: none;
            text-align: left;
          }
        }
      `}</style>

      <main className="ssw-card">
        <section className="ssw-hero">
          <div style={{ position: "relative", width: 124, height: 138, display: "grid", placeItems: "center", flexShrink: 0 }}>
            <div style={{ position: "absolute", bottom: 6, width: 74, height: 18, borderRadius: 999, background: "rgba(0,0,0,.55)", filter: "blur(2px)" }} />
            <svg viewBox="0 0 100 116" style={{ position: "relative", zIndex: 2, width: 108, height: 122, filter: tier.glow }}>
              <path d="M62 8 C63 23 53 31 46 39 C43 32 42 25 44 19 C28 28 18 44 19 63 C20 87 35 103 55 103 C76 103 90 86 90 62 C90 39 76 22 62 8 Z" fill={tier.rim} />
              <path d="M58 24 C58 35 51 42 45 48 C43 43 42 38 43 34 C31 42 25 53 26 67 C27 84 38 95 55 95 C71 95 81 82 81 65 C81 47 69 34 58 24 Z" fill={tier.body} />
              <path d="M53 56 C44 65 40 75 42 84 C44 92 50 96 58 96 C66 96 72 89 72 80 C72 71 66 63 60 57 C58 61 56 64 53 65 C53 61 53 58 53 56 Z" fill="#fffbeb" opacity={tier.core} />
            </svg>
          </div>
          <div className="ssw-hero-meta">
            <h1 style={{ margin: 0, fontSize: "clamp(54px,12vw,72px)", fontWeight: 900, lineHeight: 0.95, color: tier.accent }}>{stats.streakDays.toLocaleString("id-ID")}</h1>
            <p style={{ margin: 0, fontSize: "clamp(22px,5vw,28px)", fontWeight: 800, lineHeight: 1.15, color: tier.accent }}>hari streak</p>
            <span style={{ marginTop: 4, fontSize: 11, fontWeight: 800, letterSpacing: ".08em", padding: "4px 10px", borderRadius: 999, background: "rgba(255,255,255,.06)", border: "1px solid rgba(255,255,255,.12)", color: "#e2e8f0" }}>{tier.tag}</span>
          </div>
        </section>

        <div className="ssw-side">
          <div className="ssw-week-box">
            <div style={{ display: "grid", gridTemplateColumns: "repeat(7,1fr)", gap: 4, marginBottom: 8, fontSize: 12, fontWeight: 700, color: "#94a3b8", textAlign: "center" }}>
              {week.map((_, i) => (<span key={i} style={{ color: i === 6 ? tier.accent : undefined }}>{DAYS[(today - (6 - i) + 7) % 7]}</span>))}
            </div>
            <div style={{ display: "grid", gridTemplateColumns: "repeat(7,1fr)", alignItems: "center", padding: "8px 10px", borderRadius: 18, background: tier.pill }}>
              {week.map((lit, i) => (
                <span key={i} style={{ display: "grid", placeItems: "center", height: 26 }}>
                  <span style={{ width: 22, height: 22, borderRadius: 999, display: "grid", placeItems: "center", fontSize: 12, fontWeight: 900, background: lit ? "rgba(15,23,42,.72)" : "rgba(255,255,255,.12)", color: lit ? "#fff" : "transparent" }}>{lit ? "✓" : ""}</span>
                </span>
              ))}
            </div>
          </div>

          <p className="ssw-msg">{tier.msg} <b style={{ color: tier.accent }}>{stats.streakDays >= 7 ? "Perfect Streak" : "Sigma Streak"}</b>.</p>

          <button type="button" onClick={() => {
            lastPlayedIdRef.current = "";
            setSlideIdx(0);
            setOpen(true);
          }} style={{ width: "100%", border: 0, borderRadius: 14, padding: "13px 16px", fontSize: 13.5, fontWeight: 800, letterSpacing: ".05em", textTransform: "uppercase", cursor: "pointer", background: tier.btnBg, color: tier.btnTxt, boxShadow: tier.btnShadow }}>Sigma Wrapped</button>
        </div>
      </main>

      {open && (
        <div onClick={(e) => { if (e.target === e.currentTarget) setOpen(false); }} style={{ position: "fixed", inset: 0, zIndex: 1000, background: "rgba(4,5,8,.9)", backdropFilter: "blur(12px)", display: "grid", placeItems: "center", padding: 14 }}>
          <div onTouchStart={(e) => { touchStartX.current = e.changedTouches[0].clientX; }} onTouchEnd={(e) => { const dx = e.changedTouches[0].clientX - touchStartX.current; if (dx < -45 && slideIdx < slides.length - 1) setSlideIdx((s) => s + 1); if (dx > 45 && slideIdx > 0) setSlideIdx((s) => s - 1); }} style={{ position: "relative", overflow: "hidden", width: "min(400px,100%)", minHeight: "min(640px,88vh)", borderRadius: 26, padding: 18, background: "#09090c", border: "1px solid rgba(255,255,255,.22)", display: "flex", flexDirection: "column", justifyContent: "space-between", gap: 12, color: "#fff" }}>
            <div style={{ position: "absolute", inset: -26, zIndex: 0, backgroundImage: `url("${cover}")`, backgroundSize: "cover", backgroundPosition: "center", filter: "grayscale(100%) blur(26px) contrast(1.08) brightness(.72)", transform: "scale(1.12)", transition: "background-image .4s ease" }} />
            <div style={{ position: "absolute", inset: 0, zIndex: 1, background: "linear-gradient(180deg,rgba(7,7,10,.72),rgba(7,7,10,.5) 50%,rgba(7,7,10,.88))" }} />
            <div style={{ position: "relative", zIndex: 2, flex: 1, display: "flex", flexDirection: "column", justifyContent: "space-between", gap: 12 }}>
              <div>
                <div style={{ display: "grid", gridTemplateColumns: `repeat(${slides.length},1fr)`, gap: 6 }}>
                  {slides.map((_, i) => (<div key={i} style={{ height: 3, borderRadius: 999, background: i <= slideIdx ? "#fff" : "rgba(255,255,255,.2)" }} />))}
                </div>
                <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginTop: 10 }}>
                  <span style={{ fontSize: 10.5, fontWeight: 800, letterSpacing: ".06em", padding: "5px 10px", borderRadius: 999, background: "rgba(10,10,14,.72)", border: "1px solid rgba(255,255,255,.18)", maxWidth: "80%", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                    {currentPlaying ? `♪ #${currentPlaying.rank || activeRankIdx + 1} • ${currentPlaying.title}` : "Σ-MUSIC • WRAPPED"}
                  </span>
                  <button type="button" onClick={() => setOpen(false)} style={{ width: 32, height: 32, borderRadius: 999, border: "1px solid rgba(255,255,255,.18)", background: "rgba(10,10,14,.65)", color: "#fff", cursor: "pointer" }}>✕</button>
                </div>
              </div>

              <div style={{ flex: 1, display: "flex", flexDirection: "column", justifyContent: "center", gap: 10, minHeight: 0 }}>
                <div style={{ fontSize: 11, fontWeight: 700, letterSpacing: ".12em", color: "#d4d4d8" }}>{currentSlide.k}</div>
                <h2 style={{ margin: 0, fontSize: currentSlide.isTop10 ? 21 : 26, lineHeight: 1.16, fontWeight: 850 }}>{currentSlide.h}</h2>
                {currentSlide.n && <div style={{ fontSize: 44, lineHeight: 1.05, fontWeight: 900 }}>{currentSlide.n}</div>}
                <p style={{ margin: 0, fontSize: 13.5, lineHeight: 1.4, color: "#d4d4d8" }}>{currentSlide.s}</p>

                {currentSlide.isTop10 && (
                  <div style={{ marginTop: 4, maxHeight: 330, overflowY: "auto", display: "flex", flexDirection: "column", gap: 6, paddingRight: 2 }}>
                    {stats.topTracks.length ? stats.topTracks.map((t, i) => {
                      const isPlaying = i === activeRankIdx;
                      return (
                        <button
                          key={`${t.videoId}-${i}`}
                          type="button"
                          onClick={() => {
                            setActiveRankIdx(i);
                            if (onPlayTrack) onPlayTrack(t, stats.topTracks);
                          }}
                          style={{
                            display: "flex", alignItems: "center", gap: 10, width: "100%", textAlign: "left",
                            padding: "7px 10px", borderRadius: 12, cursor: "pointer",
                            border: isPlaying ? "1px solid #fff" : "1px solid rgba(255,255,255,.12)",
                            background: isPlaying ? "rgba(255,255,255,.16)" : "rgba(10,10,14,.65)",
                            color: "#fff",
                          }}
                        >
                          <span style={{ width: 22, fontSize: 12, fontWeight: 900, color: i < 3 ? "#facc15" : "#a1a1aa", textAlign: "center" }}>#{i + 1}</span>
                          <img src={t.thumbnail || FALLBACK} alt="" onError={(e) => { e.currentTarget.src = FALLBACK; }} style={{ width: 34, height: 34, borderRadius: 8, objectFit: "cover", filter: "grayscale(100%)" }} />
                          <div style={{ flex: 1, minWidth: 0 }}>
                            <div style={{ fontSize: 12.5, fontWeight: 750, overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{t.title}</div>
                            <div style={{ fontSize: 11, color: "#a1a1aa", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>{t.artist}</div>
                          </div>
                          <span style={{ fontSize: 10.5, fontWeight: 800, padding: "3px 7px", borderRadius: 999, background: "rgba(255,255,255,.1)", color: "#e4e4e7" }}>{t.plays}x</span>
                        </button>
                      );
                    }) : (
                      <div style={{ fontSize: 12.5, color: "#a1a1aa", padding: 12, borderRadius: 12, background: "rgba(10,10,14,.6)" }}>Belum ada riwayat putar yang cukup.</div>
                    )}
                  </div>
                )}

                {currentSlide.showBadge && currentPlaying && (
                  <div style={{ display: "inline-flex", alignItems: "center", gap: 8, alignSelf: "flex-start", padding: "6px 10px", borderRadius: 12, background: "rgba(10,10,14,.68)", border: "1px solid rgba(255,255,255,.18)", fontSize: 11.5 }}>
                    <img src={cover} alt="" onError={(e) => { e.currentTarget.src = FALLBACK; }} style={{ width: 26, height: 26, borderRadius: 7, objectFit: "cover", filter: "grayscale(100%)" }} />
                    <span>#{activeRankIdx + 1} • {currentPlaying.artist} • {currentPlaying.title}</span>
                  </div>
                )}
              </div>

              <div style={{ display: "flex", gap: 8 }}>
                <button type="button" disabled={slideIdx === 0} onClick={() => setSlideIdx((s) => Math.max(0, s - 1))} style={{ flex: 1, padding: "10px 12px", borderRadius: 12, border: "1px solid rgba(255,255,255,.2)", background: "rgba(12,12,16,.68)", color: "#fff", fontWeight: 700, cursor: "pointer", opacity: slideIdx === 0 ? 0.35 : 1 }}>Sebelumnya</button>
                <button type="button" onClick={() => { if (slideIdx < slides.length - 1) setSlideIdx((s) => s + 1); else setOpen(false); }} style={{ flex: 1, padding: "10px 12px", borderRadius: 12, border: "1px solid #f4f4f6", background: "#f4f4f6", color: "#09090b", fontWeight: 700, cursor: "pointer" }}>{slideIdx === slides.length - 1 ? "Selesai" : "Lanjut"}</button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
