export function getHdCover(track, fallbackIdx = 0) {
  const raw = (track?.thumbnail || track?.cover || "").trim();
  const vid = (track?.videoId || "").trim();

  if (raw && fallbackIdx === 0) {
    if (raw.includes("googleusercontent.com") || raw.includes("ggpht.com")) {
      return raw.replace(/=w\d+-h\d+[^&?]*/i, "=w1080-h1080-l90-rj");
    }
    if (raw.includes("ytimg.com") && vid) {
      return `https://i.ytimg.com/vi/${vid}/maxresdefault.jpg`;
    }
    return raw;
  }

  if (vid) {
    const chain = [
      `https://i.ytimg.com/vi/${vid}/maxresdefault.jpg`,
      `https://i.ytimg.com/vi/${vid}/sddefault.jpg`,
      `https://i.ytimg.com/vi/${vid}/hqdefault.jpg`,
    ];
    return chain[Math.min(fallbackIdx, chain.length - 1)];
  }

  return raw;
}
