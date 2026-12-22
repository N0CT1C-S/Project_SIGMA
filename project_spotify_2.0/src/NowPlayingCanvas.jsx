import React, { useState, useEffect } from "react";
import { Heart, X, Mic2, UserCheck, ListPlus } from "lucide-react";
import { getHdCover } from "./utils/cover";

export default function NowPlayingCanvas({
  currentTrack,
  canvasData,
  loadingCanvas,
  isLiked,
  onToggleLike,
  onAddToPlaylist,
  activeLyricText,
  nextLyricText,
  activeRomanizedText,
  activeTranslatedText,
  onOpenLyrics,
  onSelectArtist,
  onClose,
  renderArtists,
}) {
  const [viewMode, setViewMode] = useState("cover"); // "cover" | "mv"
  const [coverStep, setCoverStep] = useState(0);
  const [videoReady, setVideoReady] = useState(false);
  const [videoError, setVideoError] = useState(false);
  const [selectedArtistIdx, setSelectedArtistIdx] = useState(0);
  const [expandBio, setExpandBio] = useState(false);

  const ytFallbackThumb = currentTrack?.videoId
    ? `https://i.ytimg.com/vi/${currentTrack.videoId}/hqdefault.jpg`
    : "";

  const [artistImgSrc, setArtistImgSrc] = useState("");

  useEffect(() => {
    setCoverStep(0);
    setVideoReady(false);
    setVideoError(false);
    setSelectedArtistIdx(0);
    setExpandBio(false);
  }, [currentTrack?.videoId, currentTrack?.thumbnail]);

  const coverSrc = getHdCover(currentTrack, coverStep) || ytFallbackThumb;
  const mvVideoId = canvasData?.mvVideoId || "";
  const streamUrl = canvasData?.streamUrl || (mvVideoId ? `/api/mv-stream?videoId=${mvVideoId}` : "");

  const artistsList =
    canvasData?.artistsInfo?.length > 0
      ? canvasData.artistsInfo
      : canvasData?.artistInfo
      ? [canvasData.artistInfo]
      : currentTrack?.artist
      ? currentTrack.artist.split(",").map((n) => ({
          name: n.trim(),
          thumbnail: "",
          pelanggan: "",
          description: `Dengarkan koleksi lagu populer dan rilisan terbaru dari ${n.trim()} di Σ-Music.`,
        }))
      : [];

  const activeArtistMeta = artistsList[selectedArtistIdx] || artistsList[0] || null;

  useEffect(() => {
    const thumb = activeArtistMeta?.thumbnail
      ? activeArtistMeta.thumbnail.replace(/=w\d+-h\d+[^&?]*/i, "=w720-h720-l90-rj")
      : "";
    setArtistImgSrc(thumb || coverSrc || ytFallbackThumb);
  }, [activeArtistMeta?.name, activeArtistMeta?.thumbnail, coverSrc, ytFallbackThumb]);

  if (!currentTrack) return null;

  return (
    <aside className="space-y-4 animate-fadeIn">
      {/* Kartu Utama: Pilihan SAMPUL ALBUM | VIDEO MUSIK tanpa ikon */}
      <div className="relative aspect-[4/5] w-full rounded-3xl overflow-hidden bg-[#121217] border border-white/[0.14] shadow-2xl group">
        <img
          src={coverSrc}
          alt={currentTrack.title}
          referrerPolicy="no-referrer"
          onLoad={(e) => {
            if (e.currentTarget.naturalWidth === 120 && coverStep < 2) {
              setCoverStep((s) => s + 1);
            }
          }}
          onError={() => {
            if (coverStep < 2) setCoverStep((s) => s + 1);
          }}
          className={`absolute inset-0 w-full h-full object-cover transition-all duration-700 ${
            viewMode === "mv" && videoReady && !videoError
              ? "opacity-0"
              : "opacity-100 group-hover:scale-105"
          }`}
        />

        {viewMode === "mv" && streamUrl && !videoError && (
          <video
            key={streamUrl}
            src={streamUrl}
            poster={coverSrc}
            autoPlay
            muted
            loop
            playsInline
            onLoadedData={() => setVideoReady(true)}
            onPlaying={() => setVideoReady(true)}
            onError={() => {
              setVideoError(true);
              setVideoReady(false);
            }}
            className={`absolute inset-0 w-full h-full object-cover pointer-events-none transition-opacity duration-500 ${
              videoReady ? "opacity-100" : "opacity-0"
            }`}
          />
        )}

        <div className="absolute inset-0 bg-gradient-to-t from-black/95 via-black/20 to-black/45 pointer-events-none" />

        {/* Bar Atas: Teks SAMPUL ALBUM | VIDEO MUSIK + Tutup */}
        <div className="absolute top-3.5 left-3.5 right-3.5 flex items-center justify-between gap-2 z-10">
          <div className="inline-flex items-center p-1 rounded-full bg-black/65 backdrop-blur-md border border-white/15">
            <button
              type="button"
              onClick={() => setViewMode("cover")}
              className={`px-3 py-1 rounded-full text-[10px] font-bold uppercase tracking-wider transition cursor-pointer ${
                viewMode === "cover"
                  ? "bg-white text-black shadow"
                  : "text-zinc-300 hover:text-white"
              }`}
            >
              Album Cover
            </button>
            <button
              type="button"
              onClick={() => {
                setVideoError(false);
                setViewMode("mv");
              }}
              className={`px-3 py-1 rounded-full text-[10px] font-bold uppercase tracking-wider transition cursor-pointer ${
                viewMode === "mv"
                  ? "bg-white text-black shadow"
                  : "text-zinc-300 hover:text-white"
              }`}
            >
              {viewMode === "mv" && !videoReady && !videoError ? "Memuat Video..." : "Music Video"}
            </button>
          </div>

          <button
            type="button"
            onClick={onClose}
            className="p-1.5 rounded-full bg-black/60 hover:bg-white/25 backdrop-blur-md border border-white/15 text-zinc-200 hover:text-white transition cursor-pointer shrink-0"
            title="Tutup Panel"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Info Lagu + Tombol Tambahkan ke Playlist & Like */}
        <div className="absolute bottom-4 left-4 right-4 flex items-end justify-between gap-2.5 z-10">
          <div className="min-w-0 flex-1">
            <h3 className="text-lg font-bold text-white leading-tight truncate drop-shadow">
              {currentTrack.title}
            </h3>
            <p className="text-xs text-zinc-300 truncate mt-0.5">
              {renderArtists ? renderArtists(currentTrack.artist) : currentTrack.artist}
            </p>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            {onAddToPlaylist && (
              <button
                type="button"
                onClick={() => onAddToPlaylist(currentTrack)}
                title="Tambahkan ke Playlist"
                className="p-2.5 rounded-full bg-white/15 hover:bg-white hover:text-black text-white backdrop-blur-md transition cursor-pointer"
              >
                <ListPlus className="w-4 h-4" />
              </button>
            )}
            <button
              type="button"
              onClick={() => onToggleLike(currentTrack)}
              title="Sukai Lagu"
              className="p-2.5 rounded-full bg-white/15 hover:bg-white/25 backdrop-blur-md transition cursor-pointer"
            >
              <Heart className={`w-4 h-4 ${isLiked ? "fill-rose-400 text-rose-400" : "text-white"}`} />
            </button>
          </div>
        </div>
      </div>

      {/* Kartu Pratinjau Lirik */}
      <div
        onClick={onOpenLyrics}
        className="rounded-3xl bg-[#18181f]/95 hover:bg-[#1f1f28] border border-white/[0.14] p-4 shadow-xl transition cursor-pointer space-y-2"
      >
        <div className="flex items-center justify-between">
          <span className="text-xs font-semibold text-zinc-200 flex items-center gap-1.5">
            <Mic2 className="w-3.5 h-3.5 text-white" />
            Lirik
          </span>
          <span className="px-2.5 py-1 rounded-full bg-white/10 text-[11px] font-medium text-zinc-200">
            Lihat Lirik
          </span>
        </div>

        <div className="pt-1 space-y-1">
          <p className="text-base font-bold text-white leading-snug">
            {activeLyricText || ""}
          </p>
          {activeRomanizedText && (
            <p className="text-xs font-medium text-sky-300/90">{activeRomanizedText}</p>
          )}
          {activeTranslatedText && (
            <p className="text-xs text-zinc-300">{activeTranslatedText}</p>
          )}
          {nextLyricText && (
            <p className="text-sm font-semibold text-zinc-500 truncate pt-0.5">{nextLyricText}</p>
          )}
        </div>
      </div>

      {/* Kartu Tentang Artis */}
      <div className="rounded-3xl bg-[#18181f]/95 border border-white/[0.14] overflow-hidden shadow-xl">
        <div
          onClick={() => activeArtistMeta?.name && onSelectArtist && onSelectArtist(activeArtistMeta.name)}
          className="relative h-28 bg-zinc-900 cursor-pointer"
        >
          {artistImgSrc && (
            <img
              src={artistImgSrc}
              alt=""
              referrerPolicy="no-referrer"
              onError={() => {
                if (coverSrc && artistImgSrc !== coverSrc) {
                  setArtistImgSrc(coverSrc);
                } else if (ytFallbackThumb && artistImgSrc !== ytFallbackThumb) {
                  setArtistImgSrc(ytFallbackThumb);
                } else {
                  setArtistImgSrc("");
                }
              }}
              className="w-full h-full object-cover opacity-85"
            />
          )}
          <div className="absolute inset-0 bg-gradient-to-t from-[#18181f] via-black/30 to-transparent" />
          <span className="absolute top-3 left-3.5 text-[11px] font-semibold text-white drop-shadow">
            Tentang Artis
          </span>
        </div>

        {artistsList.length > 1 && (
          <div className="px-4 pt-2.5 flex items-center gap-1.5 overflow-x-auto no-scrollbar">
            {artistsList.map((art, idx) => (
              <button
                key={art.name + idx}
                onClick={() => setSelectedArtistIdx(idx)}
                className={`px-2.5 py-1 rounded-full text-[11px] font-semibold transition cursor-pointer shrink-0 border ${
                  idx === selectedArtistIdx
                    ? "bg-white text-black border-white"
                    : "bg-white/[0.07] text-zinc-300 border-white/10 hover:bg-white/[0.14]"
                }`}
              >
                {art.name}
              </button>
            ))}
          </div>
        )}

        <div
          onClick={() => activeArtistMeta?.name && onSelectArtist && onSelectArtist(activeArtistMeta.name)}
          className="p-4 pt-2.5 space-y-1.5 hover:bg-white/[0.03] transition cursor-pointer"
        >
          <div className="flex items-center justify-between gap-2">
            <p className="text-sm font-bold text-white truncate">
              {activeArtistMeta?.name || currentTrack.artist}
            </p>
            {activeArtistMeta?.subscribers && (
              <span className="text-[11px] text-zinc-400 flex items-center gap-1 shrink-0">
                <UserCheck className="w-3 h-3" />
                {activeArtistMeta.subscribers}
              </span>
            )}
          </div>
          <p className={`text-xs text-zinc-300 leading-relaxed whitespace-pre-line ${expandBio ? "" : "line-clamp-4"}`}>
            {activeArtistMeta?.description || `${currentTrack.artist} adalah musisi yang karyanya tersedia untuk diputar di Σ-Music.`}
          </p>
          {(activeArtistMeta?.description?.length || 0) > 160 && (
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                setExpandBio((prev) => !prev);
              }}
              className="text-[11px] font-semibold text-white/80 hover:text-white underline pt-1 cursor-pointer"
            >
              {expandBio ? "Tampilkan lebih sedikit" : "Baca selengkapnya"}
            </button>
          )}
        </div>
      </div>
    </aside>
  );
}
