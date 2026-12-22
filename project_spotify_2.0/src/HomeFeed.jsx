import React from "react";
import { Play, Pause, Shuffle, Sparkles, Heart, Mic2, Maximize2, ListPlus } from "lucide-react";

const MOODS = [
  { id: "all", label: "Semua" },
  { id: "pop", label: "Pop" },
  { id: "jazz", label: "Jazz" },
  { id: "rnb", label: "R&B" },
  { id: "hiphop", label: "Hip-Hop" },
  { id: "rock", label: "Rock" },
  { id: "lofi", label: "Lo-Fi" },
  { id: "indie", label: "Indie" },
  { id: "kpop", label: "K-Pop" },
  { id: "jpop", label: "J-Pop" },
  { id: "edm", label: "EDM" },
  { id: "energize", label: "Mengisi energi" },
  { id: "happy", label: "Senang" },
  { id: "workout", label: "Olahraga" },
  { id: "relax", label: "Bersantai" },
  { id: "rain", label: "Hujan + Perasaan" },
];

export default function HomeFeed({
  username,
  selectedMood,
  onSelectMood,
  mixTracks,
  trendingTracks,
  likedTracks,
  likedIds,
  onToggleLike,
  onAddToPlaylist,
  loadingHome,
  currentTrack,
  isPlaying,
  onPlayTrack,
  renderArtists,
  activeLyricText,
  activeRomanizedText,
  activeTranslatedText,
  onOpenLyrics,
  onOpenNowPlaying,
}) {
  const todayLabel = new Intl.DateTimeFormat("id-ID", {
    weekday: "long",
    day: "numeric",
    month: "long",
  }).format(new Date());

  const allQueue = [...mixTracks, ...trendingTracks];
  const playShuffleAll = () => {
    if (!allQueue.length) return;
    const shuffled = [...allQueue].sort(() => Math.random() - 0.5);
    onPlayTrack(shuffled[0], shuffled);
  };

  return (
    <div className="space-y-4">
      {/* Header Tanggal & Sapaan */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4 px-1">
        <div>
          <p className="text-xs font-medium text-zinc-400 capitalize">{todayLabel}</p>
          <h2 className="text-2xl sm:text-3xl font-bold tracking-tight text-white mt-0.5">
            Selamat mendengarkan, {username}
          </h2>
        </div>
        <button
          onClick={playShuffleAll}
          className="self-start sm:self-auto px-4 py-2 rounded-full bg-white/[0.12] hover:bg-white hover:text-black border border-white/15 text-xs font-semibold text-white transition cursor-pointer flex items-center gap-2"
        >
          <Shuffle className="w-3.5 h-3.5" /> Acak Mix
        </button>
      </div>

      {/* Mood Filter Chips */}
      <div onWheel={(e) => { if (e.deltaY !== 0) e.currentTarget.scrollLeft += e.deltaY; }} className="flex items-center gap-2 overflow-x-auto no-scrollbar">
        {MOODS.map((m) => (
          <button
            key={m.id}
            onClick={() => onSelectMood(m.id)}
            className={`px-4 py-2 rounded-2xl text-xs font-medium whitespace-nowrap transition cursor-pointer ${
              selectedMood === m.id
                ? "bg-white text-black font-semibold shadow-md"
                : "bg-white/[0.08] text-zinc-200 hover:bg-white/[0.15] border border-white/[0.12]"
            }`}
          >
            {m.label}
          </button>
        ))}
      </div>

      {/* Live Lyric Ticker (muncul saat lagu diputar) */}
      {currentTrack && (
        <div
          onClick={onOpenLyrics}
          className="group relative overflow-hidden rounded-2xl bg-white/[0.08] hover:bg-white/[0.12] backdrop-blur-2xl border border-white/[0.15] px-4 py-3 transition cursor-pointer flex items-center justify-between gap-3 shadow-lg"
        >
          <div className="flex items-center gap-3 min-w-0 flex-1">
            <div className="relative w-10 h-10 rounded-xl overflow-hidden shrink-0 border border-white/20">
              <img referrerPolicy="no-referrer" onError={(e) => { const vid = track?.videoId; if (vid && !e.currentTarget.dataset.fb) { e.currentTarget.dataset.fb = "1"; e.currentTarget.src = `https://i.ytimg.com/vi/${vid}/hqdefault.jpg`; } else { e.currentTarget.style.opacity = "0"; } }} src={currentTrack.thumbnail} alt="" className="w-full h-full object-cover" />
              {isPlaying && (
                <div className="absolute inset-0 bg-black/40 flex items-end justify-center gap-0.5 pb-2">
                  <span className="w-0.5 h-3 bg-white rounded-full animate-pulse" />
                  <span className="w-0.5 h-4 bg-white rounded-full animate-bounce" />
                  <span className="w-0.5 h-2.5 bg-white rounded-full animate-pulse" />
                </div>
              )}
            </div>
            <div className="min-w-0 flex-1">
              <div className="flex items-center gap-1.5 text-[10px] font-medium uppercase tracking-wider text-zinc-400">
                <Mic2 className="w-3 h-3 text-white" />
                <span className="truncate">{currentTrack.title} • Lirik Live</span>
              </div>
              <p className="text-sm font-semibold text-white truncate mt-0.5">
                {activeLyricText || "Mendengarkan musik... (Ketuk untuk buka lirik)"}
              </p>
              {activeRomanizedText && (
                <p className="text-[11px] text-sky-300/90 truncate">{activeRomanizedText}</p>
              )}
              {activeTranslatedText && (
                <p className="text-[11px] text-zinc-300 truncate">{activeTranslatedText}</p>
              )}
            </div>
          </div>

          <button
            onClick={(e) => {
              e.stopPropagation();
              onOpenNowPlaying();
            }}
            className="p-2 rounded-xl bg-white/10 hover:bg-white hover:text-black text-zinc-200 transition shrink-0 cursor-pointer"
            title="Buka Now Playing"
          >
            <Maximize2 className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Mix Lagu (5 Lagu Kurasi + Tombol Play Cepat) */}
      <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 sm:p-6 shadow-xl">
        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-2">
            <Sparkles className="w-4 h-4 text-white" />
            <h3 className="text-base sm:text-lg font-semibold text-white">{(() => { const cur = MOODS.find((x) => x.id === selectedMood); return cur && cur.id !== "all" ? `Mix ${cur.label} Untukmu` : "Mix Lagu Untukmu"; })()}</h3>
          </div>
          {mixTracks.length > 0 && (
            <button
              onClick={() => onPlayTrack(mixTracks[0], mixTracks)}
              className="w-9 h-9 rounded-full bg-white text-black flex items-center justify-center hover:scale-105 transition cursor-pointer shadow-md"
              title="Putar semua Mix"
            >
              <Play className="w-4 h-4 fill-black ml-0.5" />
            </button>
          )}
        </div>

        {loadingHome ? (
          <div className="space-y-3">
            {[...Array(5)].map((_, i) => (
              <div key={i} className="h-14 rounded-2xl bg-white/[0.08] animate-pulse" />
            ))}
          </div>
        ) : (
          <div className="divide-y divide-white/[0.07]">
            {mixTracks.map((track) => {
              const active = currentTrack?.videoId === track.videoId;
              const isLiked = likedIds.has(track.videoId);
              return (
                <div
                  key={track.videoId}
                  onClick={() => onPlayTrack(track, mixTracks)}
                  className={`group flex items-center justify-between py-2.5 px-3 rounded-2xl transition cursor-pointer ${
                    active ? "bg-white/[0.16]" : "hover:bg-white/[0.09]"
                  }`}
                >
                  <div className="flex items-center gap-3.5 min-w-0">
                    <div className="relative w-11 h-11 rounded-xl overflow-hidden bg-zinc-800 shrink-0 border border-white/15">
                      <img referrerPolicy="no-referrer" onError={(e) => { const vid = track?.videoId; if (vid && !e.currentTarget.dataset.fb) { e.currentTarget.dataset.fb = "1"; e.currentTarget.src = `https://i.ytimg.com/vi/${vid}/hqdefault.jpg`; } else { e.currentTarget.style.opacity = "0"; } }} src={track.thumbnail || `https://i.ytimg.com/vi/${track.videoId}/hqdefault.jpg`} referrerPolicy="no-referrer" onError={(e) => { e.currentTarget.onerror = null; e.currentTarget.src = `https://i.ytimg.com/vi/${track.videoId}/hqdefault.jpg`; }} alt="" className="w-full h-full object-cover" />
                      <div className={`absolute inset-0 bg-black/45 flex items-center justify-center transition ${active ? "opacity-100" : "opacity-0 group-hover:opacity-100"}`}>
                        {active && isPlaying ? <Pause className="w-4 h-4 text-white fill-white" /> : <Play className="w-4 h-4 text-white fill-white" />}
                      </div>
                    </div>
                    <div className="min-w-0">
                      <p className={`text-sm font-medium truncate ${active ? "text-white font-semibold" : "text-zinc-100"}`}>
                        {track.title}
                      </p>
                      <p className="text-xs text-zinc-300 truncate mt-0.5">{renderArtists(track.artist)}</p>
                    </div>
                  </div>
                  <div className="flex items-center gap-3 ml-3 shrink-0">
                    {onAddToPlaylist && (
                      <button
                        onClick={(e) => { e.stopPropagation(); onAddToPlaylist(track); }}
                        title="Tambahkan ke Playlist"
                        className="p-1.5 rounded-full text-zinc-400 sm:opacity-0 sm:group-hover:opacity-100 hover:bg-white/15 hover:text-white transition cursor-pointer"
                      >
                        <ListPlus className="w-4 h-4" />
                      </button>
                    )}
                    <button
                      onClick={(e) => { e.stopPropagation(); onToggleLike(track); }}
                      className={`p-1.5 rounded-full transition cursor-pointer ${isLiked ? "text-rose-400" : "text-zinc-400 sm:opacity-0 sm:group-hover:opacity-100 hover:text-white"}`}
                    >
                      <Heart className={`w-4 h-4 ${isLiked ? "fill-rose-400" : ""}`} />
                    </button>
                    <span className="text-xs text-zinc-400 font-mono">{track.duration}</span>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>

      {/* Kartu Rekomendasi & Trending */}
      <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-5 sm:p-6 shadow-xl">
        <div className="flex items-center justify-between mb-4">
          <h3 className="text-base sm:text-lg font-semibold text-white">Lagu Trending & Pilihan</h3>
          {likedTracks.length > 0 && (
            <button
              onClick={() => onPlayTrack(likedTracks[0], likedTracks)}
              className="text-xs text-rose-300 hover:text-rose-200 flex items-center gap-1.5 cursor-pointer"
            >
              <Heart className="w-3.5 h-3.5 fill-rose-400 text-rose-400" /> Putar Disukai ({likedTracks.length})
            </button>
          )}
        </div>
        <div className="grid grid-cols-2 sm:grid-cols-4 gap-3.5">
          {trendingTracks.map((track) => {
            const active = currentTrack?.videoId === track.videoId;
            return (
              <div
                key={track.videoId}
                onClick={() => onPlayTrack(track, trendingTracks)}
                className={`p-3 rounded-2xl border transition cursor-pointer group ${
                  active ? "bg-white/[0.18] border-white/30" : "bg-white/[0.05] hover:bg-white/[0.12] border-white/[0.1]"
                }`}
              >
                <div className="relative aspect-square rounded-xl overflow-hidden bg-zinc-800 mb-2.5 border border-white/10">
                  <img referrerPolicy="no-referrer" onError={(e) => { const vid = track?.videoId; if (vid && !e.currentTarget.dataset.fb) { e.currentTarget.dataset.fb = "1"; e.currentTarget.src = `https://i.ytimg.com/vi/${vid}/hqdefault.jpg`; } else { e.currentTarget.style.opacity = "0"; } }} src={track.thumbnail || `https://i.ytimg.com/vi/${track.videoId}/hqdefault.jpg`} referrerPolicy="no-referrer" onError={(e) => { e.currentTarget.onerror = null; e.currentTarget.src = `https://i.ytimg.com/vi/${track.videoId}/hqdefault.jpg`; }} alt={track.title} className="w-full h-full object-cover group-hover:scale-105 transition duration-500" />
                  <div className="absolute bottom-2 right-2 w-8 h-8 rounded-full bg-white text-black flex items-center justify-center shadow-lg opacity-0 group-hover:opacity-100 transition">
                    {active && isPlaying ? <Pause className="w-4 h-4 fill-black" /> : <Play className="w-4 h-4 fill-black ml-0.5" />}
                  </div>
                </div>
                <p className="text-xs font-semibold text-white truncate">{track.title}</p>
                <p className="text-[11px] text-zinc-400 truncate mt-0.5">{renderArtists(track.artist)}</p>
              </div>
            );
          })}
        </div>
      </section>
    </div>
  );
}
