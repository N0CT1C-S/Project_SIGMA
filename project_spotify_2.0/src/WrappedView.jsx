import React, { useState, useEffect } from "react";
import { Sparkles, Calendar, Clock, Play, Disc3, UserCheck, Flame, Loader2 } from "lucide-react";
import { apiGetWrapped } from "./api";

const PERIODS = [
  { id: "weekly", label: "Mingguan (Setiap Senin)" },
  { id: "last_week", label: "Minggu Lalu" },
  { id: "monthly", label: "Bulanan" },
  { id: "yearly", label: "Tahunan" },
];

export default function WrappedView({ username, onOpenAuth, onPlayTrack }) {
  const [period, setPeriod] = useState("weekly");
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!username) return;
    setLoading(true);
    apiGetWrapped(username, period)
      .then((res) => setData(res))
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [username, period]);

  if (!username) {
    return (
      <section className="rounded-3xl bg-white/[0.07] backdrop-blur-2xl border border-white/[0.14] p-8 text-center space-y-4">
        <Sparkles className="w-8 h-8 text-white mx-auto" />
        <h2 className="text-xl font-extrabold text-white">Σ-Music Wrapped</h2>
        <p className="text-xs text-zinc-400 max-w-md mx-auto">
          Masuk dengan Google atau Email untuk melihat rekap musik mingguanmu yang diperbarui otomatis setiap hari Senin, bulanan, dan tahunan.
        </p>
        <button
          onClick={onOpenAuth}
          className="px-5 py-2.5 rounded-full bg-white text-black text-xs font-bold hover:bg-zinc-200 transition cursor-pointer"
        >
          Masuk Sekarang
        </button>
      </section>
    );
  }

  return (
    <div className="space-y-5">
      {/* Selector Periode */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar">
          {PERIODS.map((p) => (
            <button
              key={p.id}
              onClick={() => setPeriod(p.id)}
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold transition cursor-pointer shrink-0 border ${
                period === p.id
                  ? "bg-white text-black border-white shadow"
                  : "bg-white/[0.06] text-zinc-300 border-white/10 hover:bg-white/[0.12]"
              }`}
            >
              {p.label}
            </button>
          ))}
        </div>

        {data?.nextMondayUpdate && (
          <span className="text-[11px] text-zinc-400 flex items-center gap-1.5 bg-white/[0.05] px-3 py-1.5 rounded-full border border-white/10">
            <Calendar className="w-3.5 h-3.5 text-zinc-300" />
            Update berikutnya: <strong className="text-white">{data.nextMondayUpdate}</strong>
          </span>
        )}
      </div>

      {loading || !data ? (
        <div className="rounded-3xl bg-white/[0.07] border border-white/15 h-64 flex items-center justify-center gap-2 text-sm text-zinc-300">
          <Loader2 className="w-5 h-5 animate-spin" /> Menyusun Σ-Music Wrapped...
        </div>
      ) : (
        <>
          {/* Kartu Hero Wrapped */}
          <section className="rounded-3xl bg-gradient-to-br from-white/[0.14] via-white/[0.06] to-transparent border border-white/20 p-6 sm:p-7 shadow-2xl space-y-5">
            <div className="flex flex-wrap items-start justify-between gap-4">
              <div>
                <span className="px-2.5 py-1 rounded-full bg-white text-black text-[10px] font-black uppercase tracking-wider">
                  Σ-MUSIC WRAPPED
                </span>
                <h2 className="text-2xl sm:text-3xl font-extrabold text-white mt-2">
                  {data.periodTitle}
                </h2>
                <p className="text-xs text-zinc-300 mt-1">{data.periodRange}</p>
              </div>

              {data.topSongs?.length > 0 && (
                <button
                  onClick={() => onPlayTrack(data.topSongs[0], data.topSongs)}
                  className="px-4 py-2.5 rounded-full bg-white text-black text-xs font-bold hover:scale-105 transition flex items-center gap-2 cursor-pointer shadow-lg"
                >
                  <Play className="w-3.5 h-3.5 fill-black" /> Putar Top Mix
                </button>
              )}
            </div>

            {/* Statistik Utama */}
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
              <div className="p-3.5 rounded-2xl bg-black/35 border border-white/10">
                <p className="text-[11px] text-zinc-400">Total Diputar</p>
                <p className="text-2xl font-extrabold text-white mt-0.5">{data.totalPlays}x</p>
              </div>
              <div className="p-3.5 rounded-2xl bg-black/35 border border-white/10">
                <p className="text-[11px] text-zinc-400">Waktu Dengar</p>
                <p className="text-2xl font-extrabold text-white mt-0.5">{data.totalMinutes} mnt</p>
              </div>
              <div className="p-3.5 rounded-2xl bg-black/35 border border-white/10">
                <p className="text-[11px] text-zinc-400">Artis Berbeda</p>
                <p className="text-2xl font-extrabold text-white mt-0.5">{data.uniqueArtists}</p>
              </div>
              <div className="p-3.5 rounded-2xl bg-black/35 border border-white/10">
                <p className="text-[11px] text-zinc-400">Waktu Favorit</p>
                <p className="text-sm font-bold text-white mt-1.5 flex items-center gap-1">
                  <Clock className="w-3.5 h-3.5 text-zinc-300" /> {data.peakDay}
                </p>
                <p className="text-[11px] text-zinc-400">{data.peakHour}</p>
              </div>
            </div>

            {/* Aura Kepribadian Musik */}
            {data.aura && (
              <div className="p-4 rounded-2xl bg-white/[0.06] border border-white/10 flex items-center justify-between gap-4">
                <div>
                  <p className="text-[11px] uppercase tracking-wider text-zinc-400 font-semibold">
                    Aura Musikmu
                  </p>
                  <p className="text-base font-extrabold text-white mt-0.5">{data.aura.title}</p>
                  <p className="text-xs text-zinc-300 mt-0.5">{data.aura.desc}</p>
                </div>
                <Flame className="w-7 h-7 text-amber-400 shrink-0" />
              </div>
            )}
          </section>

          {/* Top 5 Lagu & Top 5 Artis */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
            <section className="rounded-3xl bg-white/[0.07] border border-white/[0.14] p-5 space-y-3.5">
              <h3 className="text-sm font-bold text-white flex items-center gap-2">
                <Disc3 className="w-4 h-4 text-zinc-300" /> Top 5 Lagu Teratas
              </h3>
              {data.topSongs?.length === 0 ? (
                <p className="text-xs text-zinc-400 py-6 text-center">Belum ada lagu diputar pada periode ini.</p>
              ) : (
                <div className="space-y-2.5">
                  {data.topSongs.map((song, idx) => (
                    <div
                      key={song.videoId}
                      onClick={() => onPlayTrack(song, data.topSongs)}
                      className="flex items-center justify-between p-2.5 rounded-2xl bg-white/[0.05] hover:bg-white/[0.12] border border-white/10 cursor-pointer transition"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        <span className="w-5 text-xs font-mono font-bold text-zinc-400 text-center">
                          #{idx + 1}
                        </span>
                        <img
                          src={song.thumbnail}
                          alt={song.title}
                          referrerPolicy="no-referrer"
                          className="w-10 h-10 rounded-xl object-cover border border-white/15 shrink-0"
                        />
                        <div className="min-w-0">
                          <p className="text-xs font-bold text-white truncate">{song.title}</p>
                          <p className="text-[11px] text-zinc-400 truncate">{song.artist}</p>
                        </div>
                      </div>
                      <span className="text-xs font-mono font-semibold text-zinc-300 ml-2 shrink-0">
                        {song.plays}x
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </section>

            <section className="rounded-3xl bg-white/[0.07] border border-white/[0.14] p-5 space-y-3.5">
              <h3 className="text-sm font-bold text-white flex items-center gap-2">
                <UserCheck className="w-4 h-4 text-zinc-300" /> Top 5 Artis Teratas
              </h3>
              {data.topArtists?.length === 0 ? (
                <p className="text-xs text-zinc-400 py-6 text-center">Belum ada data artis pada periode ini.</p>
              ) : (
                <div className="space-y-2.5">
                  {data.topArtists.map((art, idx) => (
                    <div
                      key={art.name}
                      className="flex items-center justify-between p-2.5 rounded-2xl bg-white/[0.05] border border-white/10"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        <span className="w-5 text-xs font-mono font-bold text-zinc-400 text-center">
                          #{idx + 1}
                        </span>
                        {art.avatar ? (
                          <img
                            src={art.avatar}
                            alt={art.name}
                            referrerPolicy="no-referrer"
                            className="w-10 h-10 rounded-full object-cover border border-white/15 shrink-0"
                          />
                        ) : (
                          <div className="w-10 h-10 rounded-full bg-white/15 flex items-center justify-center text-xs font-bold text-white shrink-0">
                            {art.name[0]?.toUpperCase()}
                          </div>
                        )}
                        <p className="text-xs font-bold text-white truncate">{art.name}</p>
                      </div>
                      <span className="text-xs font-mono font-semibold text-zinc-300 ml-2 shrink-0">
                        {art.plays} putaran
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </section>
          </div>
        </>
      )}
    </div>
  );
}
