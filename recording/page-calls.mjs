// Check of /page-calls (vaadin/flow#27769): page calls with an element or
// component argument wait while that element is hidden or not attached.
// Usage: node page-calls.mjs [baseUrl]
// Each case prints ok/FAIL, what the browser shows, and which markers the
// server responses carried.
import { chromium } from 'playwright';

const base = process.argv[2] ?? 'http://localhost:8098';
// CHROME: optional browser path, when the Playwright browser is not installed
const browser = await chromium.launch(process.env.CHROME ? { executablePath: process.env.CHROME } : {});
const page = await browser.newPage({ viewport: { width: 1400, height: 900 } });
page.setDefaultTimeout(8000);

const problems = [];
page.on('console', (m) => {
  if (['error', 'warning'].includes(m.type())) problems.push(`${m.type()}: ${m.text().slice(0, 300)}`);
});
page.on('pageerror', (e) => problems.push(`pageerror: ${e.message.slice(0, 300)}`));
await page.addInitScript(() => document.addEventListener('securitypolicyviolation', (e) => console.error('CSP ' + e.effectiveDirective + ' ' + (e.sample || ''))));

// The bodies of the server responses, in order
const responses = [];
let initialHtml = '';
page.on('response', async (r) => {
  const url = r.url();
  if (url.includes('v-r=uidl') || url.includes('/page-calls')) {
    try {
      const body = await r.text();
      if (url.includes('v-r=uidl')) responses.push(body);
      else initialHtml += body;
    } catch {}
  }
});

let failures = 0;
function report(name, pass, detail) {
  if (!pass) failures++;
  console.log(`${pass ? 'ok  ' : 'FAIL'} ${name}: ${detail}`);
}
const since = () => responses.length;
const sent = (from, marker) => responses.slice(from).some((b) => b.includes(marker));
async function click(id) {
  await page.click('#' + id);
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(400);
}
const data = (id, key) => page.evaluate(([i, k]) => document.getElementById(i)?.dataset[k] ?? null, [id, key]);
const text = (id) => page.evaluate((i) => document.getElementById(i)?.textContent ?? null, id);

await page.goto(base + '/page-calls', { timeout: 180000 });
await page.waitForLoadState('networkidle');
await page.waitForTimeout(800);
const initial = () => initialHtml + responses.join('\n');

// A
{
  const leaked = initial().includes('4242');
  report('A hidden from the start, not sent', !leaked, `4242 in responses=${leaked}`);
  const from = since();
  await click('a-show');
  const points = await data('a-spark', 'points');
  report('A shown, init runs', sent(from, '4242') && points === '3', `4242 sent=${sent(from, '4242')}, points=${points}`);
}
// B
{
  let from = since();
  await click('b-hide-update');
  const leaked = sent(from, '5353');
  report('B hide then update, not sent', !leaked, `5353 sent=${leaked}, points=${await data('b-spark', 'points')}`);
  from = since();
  await click('b-show');
  const points = await data('b-spark', 'points');
  report('B shown, update runs', sent(from, '5353') && points === '4', `5353 sent=${sent(from, '5353')}, points=${points}`);
}
// C
{
  let from = since();
  await click('c-update-hide');
  const leaked = sent(from, '5454');
  report('C update then hide in same request, not sent', !leaked, `5454 sent=${leaked}, points=${await data('c-spark', 'points')}`);
  from = since();
  await click('c-show');
  const points = await data('c-spark', 'points');
  report('C shown, update runs', sent(from, '5454') && points === '5', `5454 sent=${sent(from, '5454')}, points=${points}`);
}
// D
{
  const leaked = initial().includes('7171');
  report('D hidden gauge, not sent', !leaked, `7171 in responses=${leaked}`);
  const from = since();
  await click('d-show');
  const label = await page.evaluate(() => document.querySelector('#d-gauge .acme-gauge-label')?.textContent ?? null);
  report('D shown, init before setValue', sent(from, '7171') && label === '7171 %', `7171 sent=${sent(from, '7171')}, label=${label}`);
}
// E
{
  await click('e-hide-calls');
  const seenHidden = await data('e-spark', 'seen');
  await click('e-show');
  const points = await data('e-spark', 'points');
  const seen = await data('e-spark', 'seen');
  report('E page call runs before element call', seenHidden === null && points === '6' && seen === '6', `while hidden seen=${seenHidden}; after show points=${points}, seen=${seen} (6 means the page call ran first)`);
}
// F
{
  const from = since();
  await click('f-move');
  const parent = await page.evaluate(() => document.getElementById('f-spark')?.parentElement?.id);
  const points = await data('f-spark', 'points');
  report('F update then move, call kept', sent(from, '6464') && points === '4' && parent === 'f-right', `6464 sent=${sent(from, '6464')}, points=${points}, parent=${parent}`);
}
// G
{
  let from = since();
  await click('g-update-remove');
  const leaked = sent(from, '7575');
  const present = await page.evaluate(() => !!document.getElementById('g-spark'));
  report('G update then remove, not sent', !leaked && !present, `7575 sent=${leaked}, in DOM=${present}`);
  from = since();
  const errorsBefore = problems.filter((x) => x.startsWith('pageerror')).length;
  await click('g-add');
  const points = await data('g-spark', 'points');
  report('G added back, onAttach init with current values', sent(from, '7575') && points === '5', `7575 sent=${sent(from, '7575')}, points=${points}`);
  // The PR says a call is dropped when its element is detached. Count the
  // sparkline calls with 7575 in the re-attach response: 1 = only init.
  const calls = responses.slice(from).join('').split('[1,7575,3,4,5]').length - 1;
  const errors = problems.filter((x) => x.startsWith('pageerror')).slice(errorsBefore);
  report('G held update dropped at detach (only init sent on re-attach, no browser error)', calls === 1 && errors.length === 0, `calls with 7575=${calls}, browser errors=${errors.join(' / ') || 'none'}`);
}
// G2
{
  const errorsBefore = problems.filter((x) => x.startsWith('pageerror')).length;
  let from = since();
  await click('g2-hide-update');
  const leaked = sent(from, '8686');
  from = since();
  await click('g2-remove');
  const leaked2 = sent(from, '8686');
  report('G2 hide and update, then remove later: not sent', !leaked && !leaked2, `8686 sent=${leaked}/${leaked2}`);
  from = since();
  await click('g2-add');
  const calls = responses.slice(from).join('').split('[1,8686,3]').length - 1;
  const points = await data('g2-spark', 'points');
  const errors = problems.filter((x) => x.startsWith('pageerror')).slice(errorsBefore);
  report('G2 added back: held update dropped, only init sent, no browser error', calls === 1 && points === '3' && errors.length === 0, `calls with 8686=${calls}, points=${points}, browser errors=${errors.join(' / ') || 'none'}`);
}
// S
{
  const errorsBefore = problems.filter((x) => x.startsWith('pageerror')).length;
  let from = since();
  await click('s-update-remove');
  const leaked = sent(from, '9797');
  report('S update then remove: not sent', !leaked, `9797 sent=${leaked}`);
  from = since();
  await click('s-add');
  const points = await data('s-spark', 'points');
  const errors = problems.filter((x) => x.startsWith('pageerror')).slice(errorsBefore);
  report('S added back: setup runs first, no browser error', points === '5' && errors.length === 0, `points=${points}, browser errors=${errors.join(' / ') || 'none'}`);
}
// H
{
  let from = since();
  await click('h-call');
  const leaked = sent(from, 'SECRET-H1');
  const nulls = await page.evaluate(() => window.__nullMarks ?? 0);
  report('H call before attach, held', !leaked && nulls === 0, `SECRET-H1 sent=${leaked}, null calls=${nulls}`);
  from = since();
  await click('h-attach');
  report('H attached later, call runs', (await data('h-later', 'marked')) === 'SECRET-H1', `marked=${await data('h-later', 'marked')}`);
  await click('h-same-request');
  report('H call and attach in same request', (await data('h-same', 'marked')) === 'SECRET-H2', `marked=${await data('h-same', 'marked')}`);
  from = since();
  await click('h-never');
  const nulls2 = await page.evaluate(() => window.__nullMarks ?? 0);
  report('H never attached, dropped', !sent(from, 'SECRET-H3') && nulls2 === 0, `SECRET-H3 sent=${sent(from, 'SECRET-H3')}, null calls=${nulls2}`);
}
// I (a hidden element keeps no id on the client: read it through its box)
{
  const boxed = (box) => page.evaluate((b) => document.querySelector('#' + b + ' > *')?.dataset.marked ?? null, box);
  await click('i-hide-later');
  let from = since();
  await click('i-param');
  report('I param @OptionalElement never shown: sent', sent(from, 'SECRET-I1'), `SECRET-I1 sent=${sent(from, 'SECRET-I1')}`);
  console.log(`info I1 runs in the browser at once? owner=${await data('i-owner', 'marked')}, optional=${await boxed('i-other-box')} (the client waits for the never-shown element)`);
  from = since();
  await click('i-param-bound');
  report('I param @OptionalElement hidden after shown: sent and runs', sent(from, 'SECRET-I5') && (await data('i-owner', 'marked')) === 'SECRET-I5' && (await boxed('i-later-box')) === 'SECRET-I5',
    `SECRET-I5 sent=${sent(from, 'SECRET-I5')}, owner=${await data('i-owner', 'marked')}, optional=${await boxed('i-later-box')}`);
  from = since();
  await click('i-param-hidden-owner');
  report('I hidden owner, visible @OptionalElement parameter: held', !sent(from, 'SECRET-I2'), `SECRET-I2 sent=${sent(from, 'SECRET-I2')}`);
  from = since();
  await click('i-method');
  report('I method @OptionalElement never shown: sent', sent(from, 'SECRET-I3'), `SECRET-I3 sent=${sent(from, 'SECRET-I3')}`);
  console.log(`info I3 runs in the browser at once? target=${await boxed('i-hidden-box')} (the client waits for the never-shown element)`);
  from = since();
  await click('i-method-bound');
  report('I method @OptionalElement hidden after shown: sent and runs', sent(from, 'SECRET-I6') && (await boxed('i-later-box')) === 'SECRET-I6', `SECRET-I6 sent=${sent(from, 'SECRET-I6')}, target=${await boxed('i-later-box')}`);
  from = since();
  const before = await page.evaluate(() => window.__nullMarks ?? 0);
  await click('i-method-detached');
  const after = await page.evaluate(() => window.__nullMarks ?? 0);
  report('I method @OptionalElement never attached: sent with null', sent(from, 'SECRET-I4') && after === before + 1, `SECRET-I4 sent=${sent(from, 'SECRET-I4')}, null calls ${before}->${after}`);
  from = since();
  await click('i-show');
  report('I held call runs when owner shown', sent(from, 'SECRET-I2') && (await data('i-owner', 'marked')) === 'SECRET-I2' && (await boxed('i-other-box')) === 'SECRET-I2',
    `SECRET-I2 sent=${sent(from, 'SECRET-I2')}, owner=${await data('i-owner', 'marked')}, other=${await boxed('i-other-box')}`);
  await click('i-show-target');
  console.log(`info I3 after the target is shown: target=${await boxed('i-hidden-box')}`);
}
// J
{
  let from = since();
  await click('j-call');
  report('J Component parameter hidden: held', !sent(from, 'SECRET-J1'), `SECRET-J1 sent=${sent(from, 'SECRET-J1')}`);
  from = since();
  await click('j-show');
  const marked = await page.evaluate(() => document.querySelector('#j-box > *')?.dataset.marked ?? null);
  report('J shown: runs', sent(from, 'SECRET-J1') && marked === 'SECRET-J1', `SECRET-J1 sent=${sent(from, 'SECRET-J1')}, marked=${marked}`);
}
// O
{
  const leaked = ['o-grid-row-1', 'o-tree-root', 'o-list-1', 'o-combo-1'].filter((m) => initial().includes(m));
  report('O hidden container: component data not sent', leaked.length === 0, `sent=${JSON.stringify(leaked)}`);
  await click('o-show');
  await page.waitForTimeout(800);
  const shown = await page.evaluate(() => {
    const box = document.getElementById('o-box');
    const all = (sel) => [...box.querySelectorAll(sel)].map((e) => e.textContent.trim()).filter(Boolean);
    return { grid: all('vaadin-grid:not([is-tree-grid]) vaadin-grid-cell-content'), tree: all('vaadin-grid-cell-content').filter((t) => t.startsWith('o-tree')), list: all('vaadin-virtual-list span'), tabs: all('vaadin-tab') };
  });
  await page.locator('#o-box vaadin-combo-box').locator('input').click();
  await page.waitForTimeout(500);
  const comboItems = await page.evaluate(() => [...document.querySelectorAll('vaadin-combo-box-item')].map((e) => e.textContent.trim()));
  await page.keyboard.press('Escape');
  const ok = shown.grid.includes('o-grid-row-1') && shown.tree.includes('o-tree-child') && shown.list.includes('o-list-1') && shown.tabs.includes('o-tab-2') && comboItems.includes('o-combo-1');
  report('O shown: Grid, TreeGrid, VirtualList, Tabs, ComboBox work', ok, `grid=${shown.grid.filter((t) => t.startsWith('o-'))} tree=${shown.tree} list=${shown.list} tabs=${shown.tabs} combo=${comboItems}`);
}
// Q
{
  let from = since();
  await click('q-call');
  const leaked = sent(from, 'SECRET-Q1');
  // String calls are unchanged by design: a matched fallback keeps the
  // timing of the string call in every CSP mode, so it is not held
  report('Q string call matched by @JsStringFallback, hidden element: sent as before', leaked, `SECRET-Q1 sent=${leaked}`);
  from = since();
  await click('q-show');
  const marked = await page.evaluate(() => document.querySelector('#q-box > *')?.dataset.marked ?? null);
  report('Q shown: runs', marked === 'SECRET-Q1', `marked=${marked}`);
}
// R
{
  const boxed = (box) => page.evaluate((b) => document.querySelector('#' + b + ' > *')?.dataset.marked ?? null, box);
  await click('r-method-try');
  const m = await text('r-method');
  report('R element call, @OptionalElement method: refused', m.startsWith('element: refused'), m);
  await click('r-hide-later');
  let from = since();
  await click('r-call');
  const leaked = ['SECRET-R1', 'SECRET-R2'].filter((k) => sent(from, k));
  report('R element call, @OptionalElement parameter, hidden owner (from the start / after shown): held', leaked.length === 0, `sent=${leaked.join(',') || 'none'}`);
  from = since();
  await click('r-show');
  const r1 = await boxed('r-never-box');
  const r2 = await boxed('r-later-box');
  report('R shown: both run with the parameter', r1 === 'SECRET-R1:r-other' && r2 === 'SECRET-R2:r-other', `marked=${r1} | ${r2}`);
}
// K
{
  await click('k-try');
  const p = await text('k-page');
  const e = await text('k-element');
  const linked = await data('k-first', 'linked');
  report('K two owners: page refuses, element accepts', p.startsWith('page: refused') && e === 'element: accepted' && linked === 'k-first+k-second', `${p} | ${e} | linked=${linked}`);
}
// L
{
  await click('l-try');
  const p = await text('l-page');
  const e = await text('l-element');
  report('L misplaced @OptionalElement refused both ways', p.startsWith('page: refused') && e.startsWith('element: refused'), `${p} | ${e}`);
}
// M
{
  await click('m-ping');
  await page.waitForTimeout(500);
  console.log(`info M disabled owner: ${await text('m-page')} | ${await text('m-element')} | ${await text('m-optional')}`);
}
// N
{
  await click('n-hide-later');
  await click('n-play');
  await page.waitForTimeout(1500);
  const v = await text('n-visible-result');
  const h = await text('n-hidden-result');
  const l = await text('n-later-result');
  report('N Media.play() on disabled player reports the refusal', !v.includes('waiting') && !l.includes('waiting'), `${v} | ${l}`);
  console.log(`info N never-shown disabled player: ${h}`);
  await click('n-show');
  await page.waitForTimeout(1500);
  console.log(`info N never-shown disabled player after it is shown: ${await text('n-hidden-result')}`);
}

// P (last: a failure while the response is written stops the UI)
{
  async function editFirstCell(gridId) {
    await page.locator(`#${gridId} vaadin-grid-cell-content`, { hasText: 'p-row-1' }).first().dblclick();
    await page.waitForTimeout(500);
    await page.keyboard.press('Control+A');
    await page.keyboard.type('p-new');
    await page.keyboard.press('Enter');
    await page.waitForLoadState('networkidle');
    await page.waitForTimeout(500);
  }
  await click('p-create-text');
  let created = await text('p-created');
  if (created !== 'created') {
    report('P Grid Pro text editor: created', false, created);
  } else {
    await editFirstCell('p-grid-text');
    const edited = await text('p-edited');
    report('P Grid Pro text editor: edit works', edited.includes('p-new'), `${await text('p-created')} | ${edited}`);
  }
  await click('p-create-custom');
  created = await text('p-created');
  report('P Grid Pro custom editor: created', created === 'created custom', `p-created=${created}`);
  if (created === 'created custom') {
    await editFirstCell('p-grid-custom');
    const edited = await text('p-edited');
    report('P Grid Pro custom editor: edit works', edited.includes('custom: p-new'), edited);
  }
}

console.log(`\n${failures} failure(s)`);
console.log(problems.length ? 'Browser console:\n  ' + problems.join('\n  ') : 'Browser console: clean');
await browser.close();
