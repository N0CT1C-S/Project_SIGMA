import React from "react";
import { Play, Loader2, BadgeCheck } from "lucide-react";

export default function ArtistView({
  artistProfile,
  loadingArtist,
  currentTrack,
  onPlayTrack,
  onSearchAlbum,
}) {
  if (loadingArtist || !artistProfile) {
    return (
      <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-8 shadow-xl h-80 flex items-center justify-center gap-2 text-sm text-zinc-300">
        <Loader2 className="w-5 h-5 animate-spin" /> Memuat profil artis...
      </section>
    );
  }

  return (
    <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] overflow-hidden shadow-xl">
      <div className="relative p-6 sm:p-8 bg-gradient-to-b from-white/[0.12] to-transparent flex flex-col sm:flex-row items-center sm:items-end gap-6">
        <img
          src={artistProfile.avatar}
          alt={artistProfile.name}
          className="w-32 h-32 sm:w-40 sm:h-40 rounded-full object-cover border-2 border-white/25 shadow-2xl shrink-0"
        />
        <div className="text-center sm:text-left min-w-0 flex-1">
          <div className="inline-flex items-center gap-1.5 text-xs font-medium text-sky-300 mb-1.5">
            <BadgeCheck className="w-4 h-4 fill-sky-400 text-zinc-950" /> Artis Terverifikasi
          </div>
          <h2 className="text-3xl sm:text-5xl font-extrabold tracking-tight text-white truncate">
            {artistProfile.name}
          </h2>
          <p className="text-xs text-zinc-300 mt-2">{artistProfile.subscribers}</p>
          {artistProfile.topTracks?.length > 0 && (
            <div className="mt-4 flex items-center justify-center sm:justify-start gap-3">
              <button
                onClick={() => onPlayTrack(artistProfile.topTracks[0], artistProfile.topTracks)}
                className="px-6 py-2.5 rounded-full bg-white text-black text-sm font-bold hover:scale-105 transition cursor-pointer flex items-center gap-2 shadow-lg"
              >
                <Play className="w-4 h-4 fill-black" /> Putar Populer
              </button>
            </div>
          )}
        </div>
      </div>

      <div className="p-5 sm:p-6 space-y-8">
        <div>
          <h3 className="text-base font-semibold text-white mb-3">Lagu Populer</h3>
          <div className="divide-y divide-white/[0.08]">
            {artistProfile.topTracks?.map((track, idx) => {
              const active = currentTrack?.videoId === track.videoId;
              return (
                <div
                  key={track.videoId}
                  onClick={() => onPlayTrack(track, artistProfile.topTracks)}
                  className={`group flex items-center justify-between py-2.5 px-3 rounded-2xl transition cursor-pointer ${
                    active ? "bg-white/[0.16]" : "hover:bg-white/[0.09]"
                  }`}
                >
                  <div className="flex items-center gap-3.5 min-w-0">
                    <span className="w-5 text-xs font-mono text-zinc-400 text-center shrink-0">
                      {idx + 1}
                    </span>
                    <img
                      src={track.thumbnail}
                      alt={track.title}
                      className="w-11 h-11 rounded-xl object-cover border border-white/15 shrink-0"
                    />
                    <div className="min-w-0">
                      <p className={`text-sm font-medium truncate ${active ? "text-white font-semibold" : "text-zinc-100"}`}>
                        {track.title}
                      </p>
                      <p className="text-xs text-zinc-400 truncate">{track.album}</p>
                    </div>
                  </div>
                  <span className="text-xs text-zinc-300 font-mono ml-4 shrink-0">{track.duration}</span>
                </div>
              );
            })}
          </div>
        </div>

        {artistProfile.albums?.length > 0 && (
          <div>
            <h3 className="text-base font-semibold text-white mb-3">Album & Single</h3>
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3.5">
              {artistProfile.albums.map((alb, i) => (
                <div
                  key={i}
                  onClick={() => onSearchAlbum(`${artistProfile.name} ${alb.title}`)}
                  className="p-3 rounded-2xl bg-white/[0.06] hover:bg-white/[0.14] border border-white/[0.1] transition cursor-pointer group"
                >
                  <div className="aspect-square rounded-xl overflow-hidden bg-zinc-800 mb-2.5 border border-white/10">
                    <img
                      src={alb.thumbnail}
                      alt={alb.title}
                      className="w-full h-full object-cover group-hover:scale-105 transition duration-500"
                    />
                  </div>
                  <p className="text-xs font-semibold text-white truncate">{alb.title}</p>
                  <p className="text-[11px] text-zinc-400 mt-0.5">
                    {alb.year ? `${alb.year} • ` : ""}{alb.type}
                  </p>
                </div>
              ))}
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
