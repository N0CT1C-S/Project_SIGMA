// (function () {
//   const DAYS_ID = ["Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"];

//   const defaultStats = {
//     streakDays: 7,
//     bestStreak: 12,
//     activeToday: true,
//     last7Days: [true, true, true, false, true, true, true],
//     totalMinutes: 428,
//     totalPlays: 134,
//     topTrack: { title: "Nightfall Echo", artist: "Sigma Mix" },
//     topArtist: "BABYMONSTER",
//     vibeLabel: "Late Night & Focus"
//   };

//   function animateNumber(el, target, duration = 700, suffix = "") {
//     if (!el) return;
//     const start = 0;
//     const startTime = performance.now();

//     function step(now) {
//       const progress = Math.min((now - startTime) / duration, 1);
//       const eased = 1 - Math.pow(1 - progress, 3);
//       const current = Math.round(start + (target - start) * eased);
//       el.textContent = current.toLocaleString("id-ID") + suffix;
//       if (progress < 1) requestAnimationFrame(step);
//     }

//     requestAnimationFrame(step);
//   }

//   function renderStreakWidget(stats, popAnimation = false) {
//     const days = Number(stats.streakDays || 0);
//     const wrap = document.getElementById("streak-flame-wrap");
//     const outer = document.getElementById("streak-flame-outer");
//     const inner = document.getElementById("streak-flame-inner");
//     const badge = document.getElementById("streak-tier-badge");
//     const daysEl = document.getElementById("streak-days-value");
//     const statusEl = document.getElementById("streak-status-text");
//     const gridEl = document.getElementById("streak-week-grid");

//     if (!wrap || !outer || !inner || !badge || !daysEl || !statusEl || !gridEl) return;

//     wrap.classList.remove("is-dormant", "is-active", "is-milestone", "is-pop");

//     if (days <= 0) {
//       wrap.classList.add("is-dormant");
//       outer.setAttribute("fill", "url(#flameGradDormant)");
//       inner.setAttribute("opacity", "0");
//       badge.textContent = "OFF";
//       statusEl.textContent = "Api masih padam. Putar 1 lagu hari ini buat mulai streak.";
//     } else if (days < 7) {
//       wrap.classList.add("is-active");
//       outer.setAttribute("fill", "url(#flameGradActive)");
//       inner.setAttribute("opacity", "0.75");
//       badge.textContent = "WARM";
//       statusEl.textContent = stats.activeToday
//         ? "Streak hari ini aman! Pertahankan besok."
//         : "Belum ada putar lagu hari ini—yuk nyalakan hari ini.";
//     } else {
//       wrap.classList.add("is-milestone");
//       outer.setAttribute("fill", "url(#flameGradActive)");
//       inner.setAttribute("opacity", "1");
//       badge.textContent = `${days}D+`;
//       statusEl.textContent = `Api menyala kuat! Rekor terbaik kamu: ${stats.bestStreak || days} hari.`;
//     }

//     if (popAnimation) {
//       void wrap.offsetWidth;
//       wrap.classList.add("is-pop");
//     }

//     animateNumber(daysEl, days, 550);

//     const weekData = Array.isArray(stats.last7Days) && stats.last7Days.length === 7
//       ? stats.last7Days
//       : [false, false, false, false, false, false, false];

//     const todayIdx = new Date().getDay();
//     gridEl.innerHTML = weekData
//       .map((done, i) => {
//         const dayOffset = (todayIdx - (6 - i) + 7) % 7;
//         const label = DAYS_ID[dayOffset];
//         return `<div class="streak-day-pill ${done ? "is-done" : ""}">${label}</div>`;
//       })
//       .join("");
//   }

//   function createWrappedDeck(stats) {
//     return [
//       {
//         title: "Sigma Wrapped kamu sudah siap.",
//         subtitle: "Rekap kebiasaan dengar, streak, dan lagu favorit di Σ-Music.",
//         stat: null,
//         tag: "INTRO"
//       },
//       {
//         title: "Total waktu dengar kamu",
//         subtitle: `Dari ${stats.totalPlays} kali pemutaran lagu di MonoPlay.`,
//         stat: stats.totalMinutes,
//         suffix: " mnt",
//         tag: "TIME LISTENED"
//       },
//       {
//         title: "Lagu & artis paling sering diputar",
//         subtitle: `Top Track: ${stats.topTrack.title} — ${stats.topTrack.artist} • Top Artist: ${stats.topArtist}`,
//         stat: null,
//         tag: "TOP ROTATION"
//       },
//       {
//         title: `Vibe kamu: ${stats.vibeLabel}`,
//         subtitle: `Streak puncak ${stats.bestStreak} hari dengan api yang terus dijaga.`,
//         stat: stats.bestStreak,
//         suffix: " hari",
//         tag: "SUMMARY"
//       }
//     ];
//   }

//   function initSigmaStreakAndWrapped(customStats) {
//     const stats = { ...defaultStats, ...(customStats || {}) };
//     renderStreakWidget(stats, true);

//     const modal = document.getElementById("sigma-wrapped-modal");
//     const openBtn = document.getElementById("open-wrapped-btn");
//     const closeBtn = document.getElementById("close-wrapped-btn");
//     const prevBtn = document.getElementById("wrapped-prev-btn");
//     const nextBtn = document.getElementById("wrapped-next-btn");
//     const barsEl = document.getElementById("wrapped-progress-bars");
//     const slideEl = document.getElementById("wrapped-slide-content");

//     if (!modal || !openBtn || !closeBtn || !prevBtn || !nextBtn || !barsEl || !slideEl) return;

//     const slides = createWrappedDeck(stats);
//     let idx = 0;

//     function renderSlide(i) {
//       idx = Math.max(0, Math.min(i, slides.length - 1));
//       const s = slides[idx];

//       barsEl.innerHTML = slides
//         .map((_, bIdx) => {
//           const cls = bIdx < idx ? "is-done" : bIdx === idx ? "is-active" : "";
//           return `<div class="wrapped-bar-track ${cls}"><div class="wrapped-bar-fill"></div></div>`;
//         })
//         .join("");

//       slideEl.innerHTML = `
//         <div class="wrapped-anim-item" style="--delay: 40ms; font-size: 12px; letter-spacing: 0.1em; opacity: 0.75;">${s.tag}</div>
//         <h2 class="wrapped-anim-item" style="--delay: 120ms; margin: 0; font-size: 26px; line-height: 1.2;">${s.title}</h2>
//         ${s.stat !== null ? `<div id="wrapped-counter-num" class="wrapped-big-stat wrapped-anim-item" style="--delay: 200ms;">0</div>` : ""}
//         <p class="wrapped-anim-item" style="--delay: 260ms; margin: 0; font-size: 15px; line-height: 1.5; color: #d4d4d8;">${s.subtitle}</p>
//       `;

//       if (s.stat !== null) {
//         animateNumber(document.getElementById("wrapped-counter-num"), s.stat, 800, s.suffix || "");
//       }

//       prevBtn.disabled = idx === 0;
//       nextBtn.textContent = idx === slides.length - 1 ? "Selesai" : "Lanjut";
//     }

//     openBtn.addEventListener("click", () => {
//       modal.classList.remove("hidden");
//       renderSlide(0);
//     });

//     closeBtn.addEventListener("click", () => modal.classList.add("hidden"));
//     prevBtn.addEventListener("click", () => renderSlide(idx - 1));
//     nextBtn.addEventListener("click", () => {
//       if (idx === slides.length - 1) {
//         modal.classList.add("hidden");
//       } else {
//         renderSlide(idx + 1);
//       }
//     });
//   }

//   window.initSigmaStreakAndWrapped = initSigmaStreakAndWrapped;
//   document.addEventListener("DOMContentLoaded", () => initSigmaStreakAndWrapped());
// })();