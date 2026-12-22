import React, { useEffect, useState } from "react";
import {
  ChevronDown, Play, Pause, SkipBack, SkipForward,
  Shuffle, Repeat, Heart, Mic2, Timer, ListMusic, ListPlus,
} from "lucide-react";
import { getHdCover } from "./utils/cover";

export default function NowPlayingDrawer({
  isOpen, canvasData = null, onClose, currentTrack, isPlaying, onTogglePlay,
  onPrev, onNext, currentTime, duration, onSeek, formatTime,
  activeLyricText, isLiked, onToggleLike, onAddToPlaylist, shuffleOn, onToggleShuffle,
  repeatMode, onCycleRepeat, sleepMinutes, onCycleSleepTimer,
  queue, onPlayTrack, onOpenLyricsTab, renderArtists,
}) {
  const [viewMode, setViewMode] = useState("cover"); // "cover" | "mv"
  const [coverStep, setCoverStep] = useState(0);
  const [videoReady, setVideoReady] = useState(false);
  const [videoError, setVideoError] = useState(false);

  useEffect(() => {
    setCoverStep(0);
    setVideoReady(false);
    setVideoError(false);
  }, [currentTrack?.videoId, currentTrack?.thumbnail]);

  if (!isOpen || !currentTrack) return null;

  const hdCover = getHdCover(currentTrack, coverStep);
  const mvVideoId = canvasData?.mvVideoId || "";
  const streamUrl = canvasData?.streamUrl || (mvVideoId ? `/api/mv-stream?videoId=${mvVideoId}` : "");

  return (
    <div className="fixed inset-0 z-50 bg-[#101014]/95 backdrop-blur-3xl flex flex-col justify-between p-5 sm:p-8 overflow-y-auto">
      <div className="fixed inset-0 pointer-events-none -z-10 overflow-hidden">
        <img src={hdCover} alt="" className="w-full h-full object-cover saturate-150 opacity-35 blur-[130px] scale-125" />
        <div className="absolute inset-0 bg-gradient-to-b from-black/30 via-black/60 to-[#0e0e11]" />
      </div>

      <div className="max-w-5xl w-full mx-auto flex items-center justify-between">
        <button onClick={onClose} className="p-2.5 rounded-full bg-white/10 hover:bg-white/20 text-white transition cursor-pointer">
          <ChevronDown className="w-5 h-5" />
        </button>
        <div className="text-center">
          <p className="text-[11px] uppercase tracking-widest text-zinc-400">Sedang Diputar</p>
          <p className="text-xs font-medium text-zinc-200 truncate max-w-[220px] sm:max-w-md">{currentTrack.album || "Σ-Music Engine"}</p>
        </div>
        <button
          onClick={onCycleSleepTimer}
          className={`px-3 py-1.5 rounded-full text-xs font-medium border transition cursor-pointer flex items-center gap-1.5 ${
            sleepMinutes > 0 ? "bg-white text-black border-white" : "bg-white/10 text-zinc-300 border-white/15 hover:text-white"
          }`}
        >
          <Timer className="w-3.5 h-3.5" />
          <span>{sleepMinutes > 0 ? `${sleepMinutes}m` : "Timer"}</span>
        </button>
      </div>

      <div className="max-w-5xl w-full mx-auto my-auto py-6 grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
        <div className="lg:col-span-6 flex flex-col items-center text-center space-y-4">
          {/* Pilihan SAMPUL ALBUM | VIDEO MUSIK tanpa ikon */}
          <div className="inline-flex items-center p-1 rounded-full bg-white/[0.08] border border-white/15">
            <button
              type="button"
              onClick={() => setViewMode("cover")}
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold uppercase tracking-wider transition cursor-pointer ${
                viewMode === "cover" ? "bg-white text-black shadow" : "text-zinc-300 hover:text-white"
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
              className={`px-3.5 py-1.5 rounded-full text-[11px] font-bold uppercase tracking-wider transition cursor-pointer ${
                viewMode === "mv" ? "bg-white text-black shadow" : "text-zinc-300 hover:text-white"
              }`}
            >
              {viewMode === "mv" && !videoReady && !videoError ? "Memuat Video..." : "Music Video"}
            </button>
          </div>

          <div
            className={`relative overflow-hidden shadow-[0_25px_70px_rgba(0,0,0,0.8)] border border-white/20 bg-black transition-all duration-300 ${
              viewMode === "mv"
                ? "w-full max-w-md aspect-video rounded-2xl"
                : "w-64 h-64 sm:w-76 sm:h-76 rounded-3xl"
            }`}
          >
            <img
              src={hdCover}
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
              className={`w-full h-full object-cover ${
                viewMode === "mv" && videoReady && !videoError ? "opacity-0" : "opacity-100"
              }`}
            />
            {viewMode === "mv" && streamUrl && !videoError && (
              <video
                key={streamUrl}
                src={streamUrl}
                poster={hdCover}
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
          </div>

          <div className="w-full max-w-md space-y-1">
            <div className="flex items-center justify-between gap-2.5">
              <div className="text-left min-w-0 flex-1">
                <h2 className="text-xl sm:text-2xl font-bold text-white truncate">{currentTrack.title}</h2>
                <p className="text-sm text-zinc-300 truncate">{renderArtists(currentTrack.artist)}</p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                {onAddToPlaylist && (
                  <button
                    type="button"
                    onClick={() => onAddToPlaylist(currentTrack)}
                    title="Tambahkan ke Playlist"
                    className="p-2.5 rounded-full bg-white/10 hover:bg-white hover:text-black text-white transition cursor-pointer"
                  >
                    <ListPlus className="w-5 h-5" />
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => onToggleLike(currentTrack)}
                  title="Sukai Lagu"
                  className="p-2.5 rounded-full bg-white/10 hover:bg-white/20 transition cursor-pointer"
                >
                  <Heart className={`w-5 h-5 ${isLiked ? "fill-rose-400 text-rose-400" : "text-white"}`} />
                </button>
              </div>
            </div>
            <div onClick={() => { onClose(); onOpenLyricsTab(); }} className="pt-2 min-h-[28px] cursor-pointer group">
              <p className="text-sm font-medium text-white/90 group-hover:text-white truncate transition">
                {activeLyricText || ""}
              </p>
            </div>
          </div>

          <div className="w-full max-w-md space-y-1.5">
            <input type="range" min={0} max={duration || 0} value={currentTime} onChange={onSeek} className="w-full h-1.5 bg-white/20 rounded-lg appearance-none cursor-pointer accent-white" />
            <div className="flex justify-between text-[11px] font-mono text-zinc-300">
              <span>{formatTime(currentTime)}</span>
              <span className="px-2 py-0.5 rounded bg-white/10 text-[10px] text-zinc-300">AUDIO HD • STREAM</span>
              <span>{formatTime(duration)}</span>
            </div>
          </div>

          <div className="flex items-center justify-center gap-6 pt-1">
            <button onClick={onToggleShuffle} className={`p-2 rounded-full transition cursor-pointer ${shuffleOn ? "text-white bg-white/15" : "text-zinc-400 hover:text-white"}`}>
              <Shuffle className="w-5 h-5" />
            </button>
            <button onClick={onPrev} className="text-zinc-200 hover:text-white transition cursor-pointer"><SkipBack className="w-6 h-6" /></button>
            <button onClick={onTogglePlay} className="w-14 h-14 rounded-full bg-white text-black flex items-center justify-center hover:scale-105 transition cursor-pointer shadow-xl">
              {isPlaying ? <Pause className="w-6 h-6 fill-black" /> : <Play className="w-6 h-6 fill-black ml-0.5" />}
            </button>
            <button onClick={onNext} className="text-zinc-200 hover:text-white transition cursor-pointer"><SkipForward className="w-6 h-6" /></button>
            <button onClick={onCycleRepeat} className={`p-2 rounded-full transition cursor-pointer relative ${repeatMode !== "off" ? "text-white bg-white/15" : "text-zinc-400 hover:text-white"}`}>
              <Repeat className="w-5 h-5" />
              {repeatMode === "one" && <span className="absolute -top-0.5 -right-0.5 text-[9px] font-bold bg-white text-black rounded-full w-3.5 h-3.5 flex items-center justify-center">1</span>}
            </button>
          </div>
        </div>

        <div className="lg:col-span-6 rounded-3xl bg-white/[0.07] border border-white/15 p-5 max-h-[55vh] overflow-y-auto">
          <div className="flex items-center justify-between mb-4">
            <div className="flex items-center gap-2"><ListMusic className="w-4 h-4 text-white" /><h3 className="text-sm font-semibold text-white">Setelah Ini (Antrean)</h3></div>
            <button onClick={() => { onClose(); onOpenLyricsTab(); }} className="px-3 py-1 rounded-full bg-white/10 hover:bg-white/20 text-xs text-white flex items-center gap-1.5 cursor-pointer">
              <Mic2 className="w-3.5 h-3.5" /> Lirik Penuh
            </button>
          </div>
          <div className="divide-y divide-white/[0.08]">
            {queue.map((item) => {
              const active = item.videoId === currentTrack.videoId;
              return (
                <div key={item.videoId} onClick={() => onPlayTrack(item)} className={`flex items-center justify-between py-2.5 px-2.5 rounded-xl cursor-pointer transition ${active ? "bg-white/20" : "hover:bg-white/10"}`}>
                  <div className="flex items-center gap-3 min-w-0">
                    <img src={item.thumbnail} alt="" className="w-10 h-10 rounded-lg object-cover shrink-0" />
                    <div className="min-w-0">
                      <p className={`text-xs font-medium truncate ${active ? "text-white font-bold" : "text-zinc-200"}`}>{item.title}</p>
                      <p className="text-[11px] text-zinc-400 truncate">{item.artist}</p>
                    </div>
                  </div>
                  <span className="text-[11px] font-mono text-zinc-400 ml-3">{item.duration}</span>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
}
