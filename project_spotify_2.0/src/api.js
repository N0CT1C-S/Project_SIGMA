export const API_BASE = import.meta.env.VITE_API_URL || "";

export async function apiLogin(username) {
  const res = await fetch(`${API_BASE}/api/user/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username }),
  });
  return res.json();
}

export async function apiGetPlaylists(username) {
  const res = await fetch(`${API_BASE}/api/playlists?username=${encodeURIComponent(username)}`);
  return res.json();
}

export async function apiImportPlaylist(username, url) {
  const res = await fetch(`${API_BASE}/api/playlist/import`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, url }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Gagal mentransfer playlist.");
  return data;
}

export async function apiGetPlaylistTracks(id) {
  const res = await fetch(`${API_BASE}/api/playlists/${id}`);
  return res.json();
}

export async function apiDeletePlaylist(id) {
  await fetch(`${API_BASE}/api/playlists/${id}`, { method: "DELETE" });
}

export async function apiGetLeaderboard() {
  const res = await fetch(`${API_BASE}/api/leaderboard`);
  return res.json();
}

export async function apiSearch(q) {
  const res = await fetch(`${API_BASE}/api/search?q=${encodeURIComponent(q)}`);
  return res.json();
}

export async function apiRecordListen(payload) {
  const res = await fetch(`${API_BASE}/api/listen`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  return res.json();
}

export async function apiGetHistory(username) {
  const res = await fetch(`${API_BASE}/api/history?username=${encodeURIComponent(username)}`);
  return res.json();
}

export async function apiGetHome(mood = "all") {
  const res = await fetch(`${API_BASE}/api/home?mood=${encodeURIComponent(mood)}`);
  return res.json();
}

export async function apiGetLikes(username) {
  const res = await fetch(`${API_BASE}/api/likes?username=${encodeURIComponent(username)}`);
  return res.json();
}

export async function apiToggleLike(username, track) {
  const res = await fetch(`${API_BASE}/api/likes`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, ...track }),
  });
  return res.json();
}

export async function apiTranslateLyrics(lines, target = "id") {
  const res = await fetch(`${API_BASE}/api/lyrics/translate`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ lines, target }),
  });
  return res.json();
}

export async function apiGetTrackCanvas(title, artist, videoId = "") {
  const params = new URLSearchParams({ title: title || "", artist: artist || "", videoId: videoId || "" });
  const res = await fetch(`${API_BASE}/api/track/canvas?${params.toString()}`);
  return res.json();
}

export async function apiAuthEmail(payload) {
  const res = await fetch(`${API_BASE}/api/auth/email`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Autentikasi email gagal.");
  return data;
}

export async function apiAuthGoogle(payload) {
  const res = await fetch(`${API_BASE}/api/auth/google`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Login Google gagal.");
  return data;
}

export async function apiGetWrapped(username, period = "weekly") {
  const res = await fetch(
    `${API_BASE}/api/wrapped?username=${encodeURIComponent(username)}&period=${encodeURIComponent(period)}`
  );
  return res.json();
}

export async function apiCreatePlaylist(username, title, track = null) {
  const res = await fetch(`${API_BASE}/api/playlists`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, title, track }),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Gagal membuat playlist.");
  return data;
}

export async function apiAddTrackToPlaylist(playlistId, track) {
  const res = await fetch(`${API_BASE}/api/playlists/${playlistId}/tracks`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(track),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || "Gagal menambahkan lagu ke playlist.");
  return data;
}
