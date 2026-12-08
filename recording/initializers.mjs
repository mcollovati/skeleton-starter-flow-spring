// Check of /initializers (vaadin/flow#27771): module calls as JS initializers
// (#27793) and the order of a re-run initializer (#27792). The connector
// writes each step to window.__initLog; each case compares the new entries.
// Usage: node initializers.mjs [baseUrl]   (CHROME=<path> picks a browser)
import { chromium } from 'playwright';

const base = process.argv[2] ?? 'http://localhost:8100';
const browser = await chromium.launch(process.env.CHROME ? { executablePath: process.env.CHROME } : {});
const page = await browser.newPage({ viewport: { width: 1400, height: 900 } });
page.setDefaultTimeout(8000);

const problems = [];
page.on('console', (m) => {
  if (['error', 'warning'].includes(m.type()) && !m.text().includes('LumoInjector')) problems.push(`${m.type()}: ${m.text().slice(0, 300)}`);
});
page.on('pageerror', (e) => problems.push(`pageerror: ${e.message.slice(0, 300)}`));
// Production mode logs client errors only with this flag
await page.addInitScript(() => localStorage.setItem('vaadin.browserLog', 'true'));
await page.addInitScript(() => document.addEventListener('securitypolicyviolation', (e) => console.error('CSP ' + e.effectiveDirective + ' ' + (e.sample || ''))));

const responses = [];
let initialHtml = '';
page.on('response', async (r) => {
  try {
    if (r.url().includes('v-r=uidl')) responses.push(await r.text());
    else if (r.url().endsWith('/initializers')) initialHtml += await r.text();
  } catch {}
});

let failures = 0;
function report(name, pass, detail) {
  if (!pass) failures++;
  console.log(`${pass ? 'ok  ' : 'FAIL'} ${name}: ${detail}`);
}
const fullLog = () => page.evaluate(() => [...(window.__initLog ?? [])]);
let mark = 0;
async function newEntries() {
  const all = await fullLog();
  const entries = all.slice(mark);
  mark = all.length;
  return entries;
}
async function click(id, wait = 400) {
  await page.click('#' + id);
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(wait);
}
const same = (a, b) => JSON.stringify(a) === JSON.stringify(b);
const text = (id) => page.evaluate((i) => document.getElementById(i)?.textContent ?? null, id);

await page.goto(base + '/initializers', { timeout: 180000 });
await page.waitForLoadState('networkidle');
await page.waitForTimeout(800);

// 1, 2 (first load)
{
  const entries = await newEntries();
  report('1 runs on attach, this is the module', entries.includes('init:basic:module'), JSON.stringify(entries));
  const leaked = (initialHtml + responses.join('')).includes('SECRET-HIDDEN');
  report('2 hidden from the start: initializer and call not sent', !leaked && !entries.some((e) => e.includes('SECRET-HIDDEN')), `marker sent=${leaked}`);
  await click('hidden-show');
  const shown = await newEntries();
  report('2 shown: initializer, then the call', same(shown, ['init:SECRET-HIDDEN:module', 'call:SECRET-HIDDEN:ok']), JSON.stringify(shown));
}
// 3
{
  await click('reattach-remove');
  const removed = await newEntries();
  await click('reattach-add');
  const added = await newEntries();
  report('3 detach: cleanup; attach later: new run', same(removed, ['cleanup:reattach']) && same(added, ['init:reattach:module']), `remove ${JSON.stringify(removed)}, add ${JSON.stringify(added)}`);
}
// 4
{
  await click('move-move');
  const entries = await newEntries();
  const parent = await page.evaluate(() => [...document.querySelectorAll('#move-right > div')].map((e) => e.textContent).join());
  report('4 move in one round trip: no cleanup, no run', entries.length === 0 && parent === 'move', `${JSON.stringify(entries)}, in right box: ${parent}`);
}
// 5 (#27792)
{
  await click('held-call-remove');
  const removed = await newEntries();
  await click('held-add');
  const added = await newEntries();
  report('5 call then detach, attach later: new run before the held call (#27792)', same(removed, ['cleanup:held']) && same(added, ['init:held:module', 'call:held:ok']), `remove ${JSON.stringify(removed)}, add ${JSON.stringify(added)}`);
}
// 6
{
  await click('early-add');
  const entries = await newEntries();
  report('6 element call made before addJsInitializer: the initializer still runs first (#27792)', same(entries, ['init:early:module', 'call:early:ok']), JSON.stringify(entries));
}
// 7
{
  await click('unregistered-remove-initializer');
  const unregistered = await newEntries();
  await click('unregistered-remove');
  await click('unregistered-add');
  const later = await newEntries();
  report('7 remove the registration: cleanup, no new run', same(unregistered, ['cleanup:unregistered']) && later.length === 0, `remove registration ${JSON.stringify(unregistered)}, detach and attach ${JSON.stringify(later)}`);
}
// 8
{
  await click('misuse-try');
  const none = await text('misuse-none');
  const two = await text('misuse-two');
  const kept = await text('misuse-kept');
  const result = await text('misuse-result');
  report('8 consumer rules: no call, two calls, later call, then() are refused', [none, two, kept, result].every((t) => /Exception/.test(t)), `\n       ${none}\n       ${two}\n       ${kept}\n       ${result}`);
}
// 9
{
  await click('late-add', 100);
  await click('late-remove', 100);
  await page.waitForTimeout(1500);
  const entries = await newEntries();
  report('9 cleanup from a promise, removed before it arrives: called when it arrives', same(entries, ['init:late:module', 'cleanup:late']), JSON.stringify(entries));
}
// 10
{
  const before = problems.length;
  await click('bad-add');
  const entries = await newEntries();
  const logged = problems.slice(before);
  report('10 not a cleanup: logged as an error', entries.includes('init:bad:bad') && logged.some((p) => p.includes('must resolve to a function')), `${JSON.stringify(entries)} ${JSON.stringify(logged)}`);
}
// 11
{
  await click('page-add');
  const entries = await newEntries();
  console.log(`info 11 page call after the initializer, same round trip: ${JSON.stringify(entries)} (page:...:missing means the page call ran before the initializer)`);
}
// 12
{
  await click('lazy-add', 1500);
  const entries = await newEntries();
  report('12 module of a view not shown yet: loaded and run', entries.includes('init:lazy:module'), JSON.stringify(entries));
  console.log(`info 12 element call after the lazy initializer: ${JSON.stringify(entries)} (call:lazy:missing means it ran before the initializer)`);
}
// 13
{
  await click('replace-replace');
  const entries = await newEntries();
  report('13 call, then replace the initializer: old cleanup, new run, then the call', same(entries, ['cleanup:replaced', 'init:replacement:module', 'call:replaced:ok']), JSON.stringify(entries));
}
// 14
{
  await click('call-remove');
  const entries = await newEntries();
  report('14 call, then remove the initializer: the call, then the cleanup', same(entries, ['call:removed-after-call:ok', 'cleanup:removed-after-call']), JSON.stringify(entries));
}
// 15
{
  const gaugeLabel = () => page.evaluate(() => document.querySelector('#formatter-gauge .acme-gauge-label')?.textContent ?? null);
  const before = await gaugeLabel();
  const errors = problems.length;
  await click('formatter-units');
  const after = await gaugeLabel();
  await click('formatter-raise');
  const raised = await gaugeLabel();
  report('15 gauge: new label formatter on an attached gauge', before === '40 %' && after === '40 units' && raised === '50 units' && problems.length === errors, `${before} -> ${after} -> ${raised}${problems.length > errors ? ' ' + JSON.stringify(problems.slice(errors)) : ''}`);
}
// 16-17 look for gaps that the PRs do not promise to cover: GAP is printed
// instead of a failure
function gap(name, pass, detail) {
  console.log(`${pass ? 'ok  ' : 'GAP '} ${name}: ${detail}`);
}
const probeOf = (boxId) => page.evaluate((i) => document.querySelector(`#${i} > div`)?.$probe ?? null, boxId);
// 16
{
  await click('async-add', 1500);
  const entries = await newEntries();
  gap('16 async module function: the element call waits for the connector', same(entries, ['init:async:module', 'call:async:ok']), JSON.stringify(entries));
}
// 17
{
  await click('pending-add', 100);
  await click('pending-replace', 100);
  const replaced = await newEntries();
  await page.waitForTimeout(1500);
  const resolved = await newEntries();
  const connector = await probeOf('pending-box');
  await click('pending-call');
  const later = await newEntries();
  gap('17 replace while the old call is pending: the new connector stays', connector === 'pending-new' && same(later, ['call:pending:ok']), `replace ${JSON.stringify(replaced)}, old call resolves ${JSON.stringify(resolved)}, connector now ${connector}, later call ${JSON.stringify(later)}`);
  gap('17 the call made with the replace finds the new connector', !replaced.includes('call:pending:missing') && [...replaced, ...resolved].includes('call:pending:ok'), `replace ${JSON.stringify(replaced)}, old call resolves ${JSON.stringify(resolved)}`);
}
// 18
{
  const sent = responses.length;
  await click('mutable-change');
  const sentOnChange = responses.slice(sent).join('').includes('SECRET-ADDED');
  await click('mutable-remove');
  await click('mutable-add');
  const entries = await newEntries();
  // The Javadoc (d37c1cd20b): a mutable argument is sent as it is when the
  // initializer runs, so a change shows only in the next run
  report('18 mutable argument changed later: not sent on the change, the re-run sends the current content', !sentOnChange && same(entries, ['cleanup:mutable', 'init:mutable:data=public|SECRET-ADDED']), `sent on change=${sentOnChange}, ${JSON.stringify(entries)}`);
}
// 19
{
  const leaked = (initialHtml + responses.join('')).includes('SECRET-PARENT');
  report('19 hidden parent: initializer and call not sent', !leaked, `marker sent=${leaked}`);
  await click('parent-show');
  const shown = await newEntries();
  report('19 parent shown: initializer, then the call', same(shown, ['init:SECRET-PARENT:module', 'call:SECRET-PARENT:ok']), JSON.stringify(shown));
}
// 20: another element as an argument of the initializer
const initBeforeCall = (entries, label) => {
  const init = entries.findIndex((e) => e.startsWith(`init:${label}:`));
  const call = entries.findIndex((e) => e.startsWith(`call:${label}:`));
  return init !== -1 && call !== -1 && init < call && entries[call] === `call:${label}:ok`;
};
{
  await click('other-visible-add');
  const entries = await newEntries();
  report('20 other element visible (control): initializer with it, then the call', same(entries, ['init:other-visible:other=connected', 'call:other-visible:ok']), JSON.stringify(entries));
}
{
  const errors = problems.length;
  const sent = responses.length;
  await click('other-hidden-add');
  const added = await newEntries();
  const leakedOnAdd = responses.slice(sent).join('').includes('SECRET-OTHER');
  await click('other-hidden-show');
  const shown = await newEntries();
  const all = [...added, ...shown];
  gap('20 other element hidden: the call waits for the initializer', initBeforeCall(all, 'other-hidden'), `add ${JSON.stringify(added)}, show other ${JSON.stringify(shown)}, content of other sent on add=${leakedOnAdd}${problems.length > errors ? ' ' + JSON.stringify(problems.slice(errors)) : ''}`);
}
{
  const errors = problems.length;
  await click('other-detached-add');
  const added = await newEntries();
  await click('other-detached-attach');
  const attached = await newEntries();
  const all = [...added, ...attached];
  // Page.executeJs documents null for an element that is not attached when the call is sent
  report('20 other element detached: the initializer gets null, then the call; attaching it later runs nothing', same(added, ['init:other-detached:other=null', 'call:other-detached:ok']) && attached.length === 0, `add ${JSON.stringify(added)}, attach other ${JSON.stringify(attached)}${problems.length > errors ? ' ' + JSON.stringify(problems.slice(errors)) : ''}`);
}
// 21: the module function throws before it returns
{
  let errors = problems.length;
  await click('throws-add');
  const added = await newEntries();
  const addErrors = problems.slice(errors);
  report('21 function throws: the error is logged and the element call still runs', added.includes('init:throws:throws') && added.includes('call:throws:missing') && addErrors.length > 0, `${JSON.stringify(added)} ${JSON.stringify(addErrors)}`);
  await click('throws-remove');
  errors = problems.length;
  await click('throws-readd');
  const readded = await newEntries();
  report('21 detach and attach: runs (and throws) again, then the call', same(readded, ['init:throws:throws', 'call:throws:missing']), `${JSON.stringify(readded)} ${JSON.stringify(problems.slice(errors))}`);
  errors = problems.length;
  await click('throws-unregister');
  const unregistered = await newEntries();
  report('21 remove the registration: no error, the call runs', same(unregistered, ['call:throws:missing']) && problems.length === errors, `${JSON.stringify(unregistered)} ${JSON.stringify(problems.slice(errors))}`);
}
// Dashboard: the converted Sparkline and Gauge
{
  mark = 0;
  await page.goto(base + '/', { timeout: 60000 });
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(800);
  const points = await page.evaluate(() => document.getElementById('sparkline')?.dataset.points);
  await click('refresh-trend');
  const points2 = await page.evaluate(() => document.getElementById('sparkline')?.dataset.points);
  await click('raise-gauge');
  const label = await page.evaluate(() => document.querySelector('#gauge .acme-gauge-label')?.textContent);
  report('Dashboard: sparkline and gauge with initializers', points === '5' && points2 === '8' && /52/.test(label ?? ''), `points ${points} -> ${points2}, gauge label ${label}`);
}

console.log(`\n${failures} failure(s)`);
console.log(problems.length ? 'Browser console:\n  ' + problems.join('\n  ') : 'Browser console: clean');
await browser.close();
