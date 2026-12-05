// 26 Floors Down. GPLv3 or later.
import { preparations, tips } from './loading-lines.mjs';

export function pickLine(korean, first, random = Math.random) {
  const tip = !first && random() >= 0.8;
  const pool = tip ? tips : preparations;
  const line = pool[Math.floor(random() * pool.length)][korean ? 0 : 1];
  return tip ? 'TIP: ' + line : line;
}

/** A dungeon preparation first, then the usual draws, with no line shown twice in one rotation. */
export function pickLines(korean, count, random = Math.random) {
  const lines = [pickLine(korean, true, random)];
  while (lines.length < count) {
    let line = pickLine(korean, false, random);
    for (let tries = 0; lines.includes(line) && tries < 8; tries++) line = pickLine(korean, false, random);
    if (lines.includes(line)) line = preparations.map(pair => pair[korean ? 0 : 1]).find(text => !lines.includes(text));
    lines.push(line);
  }
  return lines;
}

// The last load time on this device paces the bar. It is not game data.
export const LOAD_TIME_KEY = '26fd-load-ms';
const CEILING = 0.95;

/** Time constant that puts the end of a load as long as the remembered one at about three quarters. */
export function loadPace(previousMs) {
  const ms = Number(previousMs);
  if (previousMs == null || !Number.isFinite(ms) || ms <= 0) return 5000;
  return Math.min(15000, Math.max(1500, ms / 1.6));
}

/**
 * A slower load counts at once, a faster one only gradually, so a quick cached start does not
 * make the bar rush ahead and wait near the end on the next full download.
 */
export function rememberedLoad(previousMs, ms) {
  const previous = Number(previousMs);
  if (previousMs == null || !Number.isFinite(previous) || previous <= 0) return Math.round(ms);
  return Math.round(Math.max(ms, previous * 0.7));
}

/** Progress `t` ms after starting at `from`, always closing in on the ceiling and never reaching it. */
export function eased(from, pace, t) {
  return CEILING - (CEILING - from) * Math.exp(-Math.max(0, t) / pace);
}

/**
 * Linear keyframes sampling the eased curve. With `catchUp` the bar first moves from `from`
 * to `to` in that many ms. The browser plays them off the main thread.
 */
export function barPlan(from, pace, catchUp = 0, to = from) {
  const span = 8 * pace, duration = catchUp + span;
  const frames = catchUp > 0 ? [{ offset: 0, progress: from }] : [];
  for (let i = 0; i <= 32; i++) {
    const t = span * i / 32;
    frames.push({ offset: (catchUp + t) / duration, progress: eased(to, pace, t) });
  }
  return { duration, frames };
}

// Each line shows for four seconds; the browser keeps the rotation going while scripts run.
const SLOT = 4000, FADE = 300, LINES = 8;

export function showLoading(total) {
  let language = navigator.language, previous = null;
  try {
    language = localStorage.getItem('pref:26-floors-down:settings.xml:languages') || language;
    previous = localStorage.getItem(LOAD_TIME_KEY);
  } catch { /* Browser storage may be unavailable during startup. */ }
  const korean = /^ko(?:-|$)/i.test(language);
  document.documentElement.lang = korean ? 'ko' : 'en';
  const status = document.getElementById('status');
  const lines = document.getElementById('lines');
  const line = document.getElementById('line');
  const meter = document.getElementById('meter');
  const cover = document.getElementById('cover');
  document.getElementById('bar').setAttribute('aria-label', korean ? '게임을 불러오는 중' : 'Loading game');
  if (previous == null) {
    const note = document.getElementById('note');
    note.textContent = korean ? '처음 열 때는 게임 파일을 받아 오느라 시간이 걸립니다.'
      : 'The first launch takes a while to download the game.';
    note.hidden = false;
  }
  const animated = typeof cover.animate === 'function';
  const animations = [];
  const texts = pickLines(korean, animated ? LINES : 1);
  texts.forEach((text, i) => {
    const element = document.createElement('p');
    element.textContent = text;
    lines.append(element);
    if (!animated) return;
    const cycle = LINES * SLOT;
    animations.push(element.animate([
      { opacity: 0 }, { opacity: 1, offset: FADE / cycle }, { opacity: 1, offset: (SLOT - FADE) / cycle },
      { opacity: 0, offset: SLOT / cycle }, { opacity: 0 },
    ], { duration: cycle, delay: i * SLOT, iterations: Infinity, fill: 'backwards' }));
  });

  // Time since navigation drives the bar, so it moves even before a file completes.
  const pace = loadPace(previous);
  let bar = null, plan = barPlan(0, pace), started = 0;
  function move(next, at) {
    bar?.cancel();
    plan = next;
    started = performance.now() - at;
    if (!animated) return;
    bar = cover.animate(next.frames.map(({ offset, progress }) => (
      { offset, transform: `translateX(${(100 * progress).toFixed(2)}%)` })), { duration: next.duration, fill: 'forwards' });
    bar.currentTime = at;
  }
  move(plan, performance.now());
  function progressNow() {
    const t = Math.min(plan.duration, performance.now() - started) / plan.duration;
    const frames = plan.frames;
    for (let i = 1; i < frames.length; i++) {
      if (t <= frames[i].offset) {
        const a = frames[i - 1], b = frames[i];
        return a.progress + (b.progress - a.progress) * ((t - a.offset) / Math.max(1e-9, b.offset - a.offset));
      }
    }
    return frames[frames.length - 1].progress;
  }

  let complete = 0;
  function filesLoaded(amount) {
    complete += amount;
    // Only starting the engine and drawing the first screen remain: move ahead quickly.
    if (amount > 0 && complete === total) {
      const now = progressNow();
      move(barPlan(now, 1500, now < 0.85 ? 300 : 0, Math.max(now, 0.85)), 0);
    }
  }
  performance.mark('26fd-loader-initialized');

  let waiting = false, interrupted = document.hidden;
  const hidden = () => { if (document.hidden) interrupted = true; };
  document.addEventListener('visibilitychange', hidden);
  function stop() {
    document.removeEventListener('visibilitychange', hidden);
    bar?.cancel();
    for (const animation of animations) animation.cancel();
  }
  function message(text) {
    lines.hidden = meter.hidden = text !== null;
    line.hidden = text === null;
    line.textContent = text || '';
  }
  window.addEventListener('pagehide', stop, { once: true });
  let failed = false;
  return {
    filesLoaded,
    waitingForGame(value) {
      if (failed || waiting === value) return;
      waiting = value;
      interrupted = true;
      message(waiting ? (korean ? '이전 버전의 게임 화면을 닫으면 새 버전이 시작됩니다.'
        : 'Close the older version of the game to start this version.') : null);
    },
    ready() {
      if (failed) return;
      performance.mark('26fd-interactive');
      // A load that waited on another window or in the background would mislead the next pace.
      if (!interrupted) {
        try { localStorage.setItem(LOAD_TIME_KEY, String(rememberedLoad(previous, performance.now()))); }
        catch { /* The next load keeps the default pace. */ }
      }
      stop();
      status.hidden = true;
      document.getElementById('canvas').addEventListener('pointerup',
        () => performance.mark('26fd-first-tap'), {once: true, capture: true});
    },
    failed(error) {
      failed = true;
      console.error(error);
      stop();
      document.getElementById('canvas').hidden = true;
      status.hidden = false;
      message(korean ? '게임을 열 수 없습니다. 앱을 다시 열어 주세요.' : 'Could not open the game. Please reopen the app.');
    },
  };
}
