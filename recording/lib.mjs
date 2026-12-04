// Recording helpers for the CSP demo videos.
// A video is one browser page, captured with the Chrome screencast and
// encoded to H.264 by ffmpeg. Captions, a visible pointer and a panel of
// Content Security Policy violations are drawn into the page.
import { chromium } from 'playwright';
import { spawn, execFileSync } from 'node:child_process';
import { createRequire } from 'node:module';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const require = createRequire(import.meta.url);
const FFMPEG = require('ffmpeg-static');
export const W = 1600, H = 900, FPS = 25;
export const HERE = path.dirname(fileURLToPath(import.meta.url));
export const REPO = path.resolve(HERE, '..');
export const OUT = path.join(HERE, 'videos');

// ---------------------------------------------------------------- overlays
const OVERLAY = () => {
  if (window !== window.top) return;
  if (document.getElementById('demo-caption')) return;
  window.__demoOverlay = true;
  const css = `
    #demo-caption{position:fixed;left:50%;bottom:28px;transform:translateX(-50%);max-width:78%;
      background:rgba(20,20,30,.88);color:#fff;font:500 25px/1.35 'Liberation Sans',sans-serif;padding:14px 26px;
      border-radius:12px;box-shadow:0 6px 24px rgba(0,0,0,.35);z-index:2147483647;pointer-events:none;
      text-align:center;margin:0;border:0;inset:auto auto 28px 50%;}
    #demo-caption:empty{display:none}
    #demo-cursor{position:fixed;left:0;top:0;width:28px;height:28px;margin:0;padding:0;border:0;background:none;
      z-index:2147483647;pointer-events:none;inset:auto;overflow:visible;transition:transform .05s linear}
    #demo-cursor .ring{position:absolute;left:-16px;top:-16px;width:32px;height:32px;border-radius:50%;
      background:rgba(255,200,0,.45);transform:scale(0);transition:transform .15s}
    #demo-cursor.down .ring{transform:scale(1)}
    #demo-csp{position:fixed;top:70px;right:16px;width:470px;background:rgba(20,20,30,.92);color:#eee;
      font:14px/1.4 'Liberation Mono',monospace;padding:10px 14px;border-radius:10px;z-index:2147483646;
      pointer-events:none;margin:0;border:0;inset:70px 16px auto auto;box-shadow:0 6px 24px rgba(0,0,0,.35)}
    #demo-csp b{font:600 15px 'Liberation Sans',sans-serif}
    #demo-csp .ok{color:#7ee787} #demo-csp .bad{color:#ff7b72} #demo-csp .rep{color:#f2cc60}
    #demo-csp div.v{white-space:nowrap;overflow:hidden;text-overflow:ellipsis}`;
  const install = () => {
    if (document.getElementById('demo-caption')) return;
    const style = document.createElement('style'); style.textContent = css;
    document.documentElement.appendChild(style);
    const mk = (tag, id) => { const e = document.createElement(tag); e.id = id;
      if (e.showPopover) e.setAttribute('popover', 'manual'); document.documentElement.appendChild(e); return e; };
    const cap = mk('div', 'demo-caption');
    const panel = mk('div', 'demo-csp'); panel.style.display = 'none';
    const cur = mk('div', 'demo-cursor');
    cur.innerHTML = '<div class="ring"></div><svg width="28" height="28" viewBox="0 0 28 28"><path d="M3 2 L3 22 L8.5 17 L12 25 L15.5 23.5 L12 15.8 L19.5 15.8 Z" fill="#111" stroke="#fff" stroke-width="1.6"/></svg>';
    const st = window.__demoLast || { x: -50, y: -50 };
    cur.style.transform = `translate(${st.x}px,${st.y}px)`;
    const raise = () => { for (const e of [panel, cap, cur]) { try { if (e.matches(':popover-open')) e.hidePopover(); e.showPopover(); } catch (_) {} } };
    window.__demoRaise = raise; raise();
    document.addEventListener('mousemove', (e) => { window.__demoLast = { x: e.clientX, y: e.clientY };
      cur.style.transform = `translate(${e.clientX}px,${e.clientY}px)`; }, true);
    document.addEventListener('mousedown', () => { cur.classList.add('down'); raise(); }, true);
    document.addEventListener('mouseup', () => setTimeout(() => cur.classList.remove('down'), 120), true);
    // re-raise above Vaadin overlays that open later
    let lastCount = 0;
    setInterval(() => { const n = document.querySelectorAll(':popover-open').length; if (n !== lastCount) { lastCount = n; raise(); } }, 200);
    // CSP violations of this page
    const groups = new Map();
    const render = () => {
      const all = [...groups.values()];
      const enforced = all.filter((g) => g.d === 'enforce').reduce((n, g) => n + g.n, 0);
      const reported = all.filter((g) => g.d !== 'enforce').reduce((n, g) => n + g.n, 0);
      panel.innerHTML = '<b>Browser console: CSP messages of this page</b><br>' +
        (all.length === 0 ? '<span class="ok">none</span>'
          : '<span class="bad">' + enforced + ' blocked</span> &middot; <span class="rep">' + reported + ' reported only</span>') +
        all.slice(-7).map((g) => '<div class="v ' + (g.d === 'enforce' ? 'bad' : 'rep') + '">' + (g.d === 'enforce' ? 'BLOCKED ' : 'REPORT ') + g.t + (g.n > 1 ? ' (x' + g.n + ')' : '') + '</div>').join('');
    };
    document.addEventListener('securitypolicyviolation', (e) => {
      let what = e.blockedURI;
      if (what === 'eval') what = 'eval / new Function';
      else if (what === 'inline') what = 'inline script or handler';
      else { try { what = new URL(what).origin; } catch (_) {} }
      const key = e.disposition + e.effectiveDirective + what;
      const g = groups.get(key) || { d: e.disposition, t: e.effectiveDirective + ': ' + what, n: 0 };
      g.n++; groups.set(key, g); render();
    });
    render();
    window.__demoSet = (s) => { cap.textContent = s.caption || ''; panel.style.display = s.panel ? '' : 'none'; raise(); };
    if (window.__demoState) window.__demoState().then((s) => window.__demoSet(s));
  };
  if (document.documentElement) install(); else document.addEventListener('DOMContentLoaded', install);
  document.addEventListener('DOMContentLoaded', install);
};

// ---------------------------------------------------------------- recorder
/** Seconds to read a text: 2 words a second, plus 1.5 s. */
export function readTime(text) { return text.split(/\s+/).length / 2 + 1.5; }

export class Video {
  constructor(name) { this.name = name; this.state = { caption: '', panel: false }; }

  async start() {
    fs.mkdirSync(OUT, { recursive: true });
    this.browser = await chromium.launch({ args: ['--hide-scrollbars', '--font-render-hinting=none'] });
    this.context = await this.browser.newContext({ viewport: { width: W, height: H }, locale: 'en-US' });
    await this.context.exposeBinding('__demoState', () => this.state);
    await this.context.addInitScript(OVERLAY);
    this.page = await this.context.newPage();
    this.page.setDefaultTimeout(15000);
    this.mp4 = path.join(OUT, `${this.name}.mp4`);
    this.ff = spawn(FFMPEG, ['-y', '-loglevel', 'error', '-f', 'image2pipe', '-framerate', String(FPS), '-c:v', 'mjpeg', '-i', '-',
      '-vf', `scale=${W}:${H}:flags=lanczos,format=yuv420p`, '-c:v', 'libx264', '-preset', 'slow', '-crf', '20',
      '-tune', 'stillimage', '-movflags', '+faststart', this.mp4], { stdio: ['pipe', 'inherit', 'inherit'] });
    this.cdp = await this.context.newCDPSession(this.page);
    this.last = null; this.lastTs = null; this.written = 0; this.t0 = null;
    this.cdp.on('Page.screencastFrame', async (f) => {
      this.cdp.send('Page.screencastFrameAck', { sessionId: f.sessionId }).catch(() => {});
      this.emit(Buffer.from(f.data, 'base64'), f.metadata.timestamp);
    });
    await this.cdp.send('Page.startScreencast', { format: 'jpeg', quality: 92, maxWidth: W, maxHeight: H, everyNthFrame: 1 });
    // the screencast only sends a frame on a change: keep a clock running
    this.tick = setInterval(() => { if (this.last) this.emit(null, Date.now() / 1000); }, 200);
  }

  /** Stops writing frames, for a wait that the video should not show. */
  pause() { this.paused = Date.now() / 1000; }
  resume() { if (this.paused) { this.t0 += Date.now() / 1000 - this.paused; this.paused = null; } }

  emit(buf, ts) {
    if (this.paused) { if (buf) this.last = buf; return; }
    if (this.t0 === null) { if (!buf) return; this.t0 = ts; }
    const due = Math.floor((ts - this.t0) * FPS);
    if (this.last) while (this.written < due) { this.ff.stdin.write(this.last); this.written++; }
    if (buf) this.last = buf;
  }

  async stop() {
    await this.wait(0.6);
    clearInterval(this.tick);
    await this.cdp.send('Page.stopScreencast').catch(() => {});
    this.emit(null, Date.now() / 1000);
    this.ff.stdin.write(this.last); this.ff.stdin.end();
    await new Promise((r) => this.ff.on('close', r));
    await this.browser.close();
    const secs = (this.written / FPS).toFixed(1);
    console.log(`${this.mp4}  ${secs}s`);
  }

  wait(s) { return new Promise((r) => setTimeout(r, s * 1000)); }

  async sync() { await this.page.evaluate((s) => window.__demoSet && window.__demoSet(s), { ...this.state, panel: this.state.panel && !this.onSlide }).catch(() => {}); }

  /** Shows a caption long enough to read it and look at the screen (2 words a second, plus 1.5 s; more on a slide). */
  async say(text, min = 3) {
    this.state.caption = text; await this.sync();
    await this.wait(Math.max(min, readTime(text) + (this.onSlide ? 1.5 : 0)));
  }
  async caption(text) { this.state.caption = text; await this.sync(); }
  async panel(on) { this.state.panel = on; await this.sync(); }

  /** Opens a page. Its caption is shown at once; the old caption is removed. */
  async open(url, settle = 1.2, caption = '') {
    this.onSlide = false;
    this.state.caption = caption;
    await this.page.goto(url);
    await this.sync();
    await this.page.waitForLoadState('networkidle', { timeout: 4000 }).catch(() => {});
    await this.sync();
    const t0 = Date.now();
    await this.wait(settle);
    return t0;
  }

  /** Moves the pointer to the element in visible steps. */
  async point(locator, dx = 0.5, dy = 0.5) {
    const l = typeof locator === 'string' ? this.page.locator(locator).first() : locator;
    await l.scrollIntoViewIfNeeded();
    const b = await l.boundingBox();
    if (!b) throw new Error('no box for ' + locator);
    const x = b.x + b.width * dx, y = b.y + b.height * dy;
    const from = this.pos || { x: W / 2, y: H / 2 };
    const steps = Math.max(8, Math.min(30, Math.round(Math.hypot(x - from.x, y - from.y) / 25)));
    await this.page.mouse.move(x, y, { steps });
    this.pos = { x, y };
    await this.wait(0.25);
    return l;
  }
  async click(locator, after = 0.8) {
    await this.point(locator);
    await this.page.mouse.down(); await this.wait(0.1); await this.page.mouse.up();
    await this.wait(after);
  }
  async type(locator, text, after = 0.5) {
    await this.click(locator, 0.2);
    await this.page.keyboard.type(text, { delay: 70 });
    await this.wait(after);
  }
  async press(key, after = 0.6) { await this.page.keyboard.press(key); await this.wait(after); }

  /** A terminal drawn over the page, so that the page keeps its state. */
  async term(title, text) {
    await this.page.evaluate(([t, x]) => {
      let e = document.getElementById('demo-term');
      if (!e) { e = document.createElement('div'); e.id = 'demo-term'; if (e.showPopover) e.setAttribute('popover', 'manual');
        e.style.cssText = 'position:fixed;inset:auto 16px 120px auto;width:900px;max-height:430px;overflow:hidden;margin:0;border:0;background:#0d0d12;color:#ddd;font:16px/1.45 Liberation Mono,monospace;padding:14px 18px;border-radius:10px;box-shadow:0 8px 30px rgba(0,0,0,.5);z-index:2147483645;white-space:pre-wrap;pointer-events:none';
        document.documentElement.appendChild(e); }
      e.innerHTML = '<div style="color:#7aa2f7;font:600 17px Liberation Sans,sans-serif;margin-bottom:8px">' + t + '</div>' + x;
      e.style.display = ''; try { e.showPopover(); } catch (_) {} if (window.__demoRaise) window.__demoRaise();
    }, [esc(title), text.split('\n').map((l) => /JsExpression|redefine|hot|Stable|live/.test(l) ? '<span style="background:rgba(224,175,104,.3);color:#fff">' + esc(l) + '</span>' : esc(l)).join('\n')]);
  }
  async termHide() { await this.page.evaluate(() => { const e = document.getElementById('demo-term'); if (e) e.style.display = 'none'; }); }

  // ------------------------------------------------------------ slides
  async slide(body, { seconds = 0, scroll = false, caption = '' } = {}) {
    this.onSlide = true;
    await this.page.setContent(slideHtml(body));
    await this.page.evaluate(OVERLAY);
    this.state.caption = caption;
    await this.page.evaluate((s) => window.__demoSet && window.__demoSet({ ...s, panel: false }), this.state);
    const shown = Date.now();
    if (scroll) {
      const extra = await this.page.evaluate(() => document.scrollingElement.scrollHeight - innerHeight);
      if (extra > 0) {
        await this.wait(2);
        const steps = Math.ceil(extra / 3);
        for (let i = 0; i < steps; i++) { await this.page.evaluate(() => scrollBy(0, 3)); await this.wait(0.03); }
        await this.wait(4);
      }
    }
    if (caption) await this.wait(Math.max(0, readTime(caption) + 1.5 - (Date.now() - shown) / 1000));
    if (seconds) await this.wait(seconds);
  }
  async title(title, subtitle = '', seconds = 0) {
    const prev = this.state.caption; this.state.caption = '';
    seconds = Math.max(seconds, 3 + readTime(title + ' ' + subtitle.replace(/<[^>]+>/g, '')));
    await this.slide(`<div class="title"><div class="kicker">Strict Content Security Policy in Vaadin 25.4</div><h1>${esc(title)}</h1><p>${subtitle}</p></div>`, { seconds });
    this.state.caption = prev;
  }
}

// ---------------------------------------------------------------- content
export const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

const JAVA_KW = /\b(public|private|protected|static|final|class|interface|extends|implements|return|new|void|import|package|default|this|if|else|for|var|true|false|null|export|function|const|let)\b/g;
export function highlight(line) {
  // escape, then color strings, comments, annotations, keywords
  let s = esc(line);
  const parts = [];
  s = s.replace(/(&quot;|"(?:[^"\\]|\\.)*"|'(?:[^'\\]|\\.)*'|`[^`]*`)/g, (m) => { parts.push(`<span class="str">${m}</span>`); return `\u0000${parts.length - 1}\u0000`; });
  s = s.replace(/(\/\/.*$|^\s*\*.*$|\/\*.*$)/, (m) => { parts.push(`<span class="com">${m}</span>`); return `\u0000${parts.length - 1}\u0000`; });
  s = s.replace(JAVA_KW, '<span class="kw">$1</span>').replace(/(^|[^\w"])(@\w+)/g, '$1<span class="ann">$2</span>');
  return s.replace(/\u0000(\d+)\u0000/g, (_, i) => parts[+i]);
}

export function git(...args) { return execFileSync('git', ['-C', REPO, ...args], { encoding: 'utf8', maxBuffer: 50e6 }); }
export function tag(step) { return git('tag', '-l', `demo/${step}-*`).trim().split('\n')[0]; }

/** A unified diff between two steps, as a slide body. */
export function diffBody(title, from, to, files, { context = 2, skip = [] } = {}) {
  const raw = git('diff', `-U${context}`, tag(from), tag(to), '--', ...files);
  let html = '', file = '';
  for (const line of raw.split('\n')) {
    if (line.startsWith('diff --git')) { file = line.split(' b/')[1]; continue; }
    if (/^(index |--- |\+\+\+ |new file|deleted file|similarity|rename )/.test(line)) continue;
    if (skip.some((r) => r.test(line))) continue;
    if (line.startsWith('@@')) { html += `<div class="hunk">${esc(file.split('/').slice(-1)[0])}<span>${esc(line.replace(/^@@[^@]*@@/, ''))}</span></div>`; continue; }
    const cls = line[0] === '+' ? 'add' : line[0] === '-' ? 'del' : 'ctx';
    html += `<div class="l ${cls}"><i>${line[0] === '+' ? '+' : line[0] === '-' ? '−' : ' '}</i>${highlight(line.slice(1)) || ' '}</div>`;
  }
  return `<h2>${title}</h2><div class="code">${html}</div>`;
}

/** A whole file (or a part of it) at a step. */
export function fileBody(title, step, file, { from = 1, to = 9999, mark = [] } = {}) {
  const lines = git('show', `${tag(step)}:${file}`).split('\n').slice(from - 1, to);
  const html = lines.map((l, i) => `<div class="l ${mark.includes(i + from) ? 'mark' : 'ctx'}"><i>${i + from}</i>${highlight(l) || ' '}</div>`).join('');
  return `<h2>${title}</h2><div class="code file"><div class="hunk">${esc(file.split('/').pop())}</div>${html}</div>`;
}

/** Terminal output as a slide body; lines matching mark are highlighted. */
export function termBody(title, text, { mark = [] } = {}) {
  const html = text.split('\n').map((l) => `<div class="${mark.some((r) => r.test(l)) ? 'tmark' : ''}">${esc(l) || ' '}</div>`).join('');
  return `<h2>${title}</h2><div class="term">${html}</div>`;
}

function slideHtml(body) {
  return `<!doctype html><html><head><meta charset="utf-8"><style>
  html,body{margin:0;background:#16161e;color:#e6e6e6;font-family:'Liberation Sans',sans-serif}
  body{padding:34px 54px 140px}
  h2{font:600 34px 'Liberation Sans',sans-serif;margin:0 0 20px;color:#fff}
  .title{height:760px;display:flex;flex-direction:column;justify-content:center;padding-left:40px}
  .title .kicker{color:#7aa2f7;font:600 24px 'Liberation Sans',sans-serif;letter-spacing:.04em;text-transform:uppercase}
  .title h1{font:700 68px/1.1 'Liberation Sans',sans-serif;margin:18px 0;color:#fff}
  .title p{font:400 30px/1.45 'Liberation Sans',sans-serif;color:#c0caf5;max-width:1250px}
  .code,.term{font:19px/1.5 'Liberation Mono',monospace;border-radius:10px;overflow:hidden}
  .code{background:#1f2335}
  .code .l{white-space:pre;padding:0 16px 0 0;min-height:1.5em}
  .code .l i{display:inline-block;width:52px;text-align:right;padding-right:14px;color:#565f89;font-style:normal}
  .code .add{background:rgba(46,160,67,.22)} .code .add i{color:#7ee787}
  .code .del{background:rgba(248,81,73,.20)} .code .del i{color:#ff7b72}
  .code .mark{background:rgba(122,162,247,.22)}
  .hunk{background:#292e42;color:#7aa2f7;padding:6px 16px;font-weight:600}
  .hunk span{color:#565f89;font-weight:400;margin-left:14px}
  .kw{color:#bb9af7} .str{color:#9ece6a} .ann{color:#e0af68} .com{color:#737aa2;font-style:italic}
  .term{background:#0d0d12;color:#c8c8c8;padding:14px 18px;white-space:pre-wrap;word-break:break-all;font-size:17px}
  .term .tmark{color:#fff;background:rgba(224,175,104,.25)}
  .cards{display:grid;grid-template-columns:1fr 1fr;gap:22px;margin-top:10px}
  .card{background:#1f2335;border-radius:12px;padding:20px 26px;font-size:24px;line-height:1.45}
  .card h3{margin:0 0 8px;color:#7aa2f7;font-size:26px}
  ul.big{font-size:28px;line-height:1.6} ul.big li{margin-bottom:8px}
  code{font-family:'Liberation Mono',monospace;background:#292e42;padding:1px 7px;border-radius:5px;font-size:.92em}
  .good{color:#7ee787} .bad{color:#ff7b72} .warn{color:#e0af68}
  #demo-caption{background:#33395a !important;border:1px solid #4b5383 !important}
  </style></head><body>${body}</body></html>`;
}
