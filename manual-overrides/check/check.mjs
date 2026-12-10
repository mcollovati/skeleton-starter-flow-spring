// Checks the cases of README.md in headless Chrome against a running
// production jar. Usage:
//   PW_CORE=<path to playwright-core> node check/check.mjs overrides|baseline [baseUrl]
// "overrides": the jar runs without repro.no-overrides; every case must
// compile. "baseline": the jar runs with -Drepro.no-overrides=true; the
// browser must block every case.
import { createRequire } from 'node:module';
const require = createRequire(import.meta.url);
const { chromium } = require(process.env.PW_CORE || 'playwright-core');

const mode = process.argv[2];
const base = process.argv[3] || 'http://localhost:8080';
if (mode !== 'overrides' && mode !== 'baseline') {
  console.error('usage: check.mjs overrides|baseline [baseUrl]');
  process.exit(2);
}
const WORKS = 'Function=3.14; eval=42; instanceof=true';
const BLOCKED = /Function blocked: EvalError; eval blocked: EvalError/;

let failures = 0;
function check(name, ok, detail) {
  console.log(`${ok ? 'PASS' : 'FAIL'} ${mode} ${name}: ${detail}`);
  if (!ok) failures++;
}
function caseOk(value) {
  return mode === 'overrides' ? value === WORKS : BLOCKED.test(value || '');
}

const browser = await chromium.launch({
  executablePath: process.env.CHROME || '/usr/bin/google-chrome',
  args: ['--no-sandbox'],
});

async function open(path) {
  const page = await browser.newPage();
  const messages = [];
  page.on('console', (m) => {
    if (m.type() === 'error' || m.type() === 'warning') {
      messages.push(`${m.type()}: ${m.text()}`);
    }
  });
  page.on('pageerror', (e) => messages.push(`page error: ${e}`));
  const response = await page.goto(base + path);
  return { page, messages, response };
}

// Only locators and getAttribute, which run in the utility world of
// Playwright. page.evaluate and waitForFunction run through the eval() of the
// page, which the overrides wrap, so they would log "No entry for eval()".
// waitForSelector is not used either: it returns an element handle, and
// Playwright builds the preview of a handle with eval() too.
const attr = (page, name) =>
  page.getAttribute("html", "data-" + name.replace(/[A-Z]/g, (c) => "-" + c.toLowerCase()));
const attrSet = (page, name, timeout) =>
  page.locator(`html[data-${name.replace(/[A-Z]/g, (c) => "-" + c.toLowerCase())}]`)
    .waitFor({ state: "attached", timeout }).catch(() => {});
const changed = (page, selector, timeout) =>
  page.locator(selector, { hasNotText: /^-$/ }).waitFor({ timeout }).catch(() => {});

// Main view: header, eager, route, call, executeJs
{
  const { page, messages, response } = await open('/');
  const policy = response.headers()['content-security-policy'] || '';
  check('header', policy.includes("script-src 'nonce-") && !policy.includes('unsafe-eval'),
    policy || '<none>');
  await attrSet(page, "addonRoute", 30000);
  const eager = await attr(page, 'addonEager');
  check('eager', caseOk(eager), eager);
  const route = await attr(page, 'addonRoute');
  check('route', caseOk(route), route);

  await page.click('#addon');
  await changed(page, "#addon-result", 15000);
  const call = await page.textContent('#addon-result');
  check('call', caseOk(call), call);

  await page.click('#exec');
  await changed(page, "#exec-result", 15000);
  const exec = await page.textContent('#exec-result');
  check('executeJs string', exec === 'server threw: ContentSecurityPolicyViolationException', exec);

  // lazy after navigation
  await page.click('#to-lazy');
  await page.locator('#lazy-view').waitFor({ timeout: 15000 }).catch(() => {});
  await attrSet(page, "addonLazy", 15000);
  const lazy = await attr(page, 'addonLazy');
  check('lazy after navigation', caseOk(lazy), lazy);
  if (mode === 'overrides') {
    check('console', messages.length === 0, JSON.stringify(messages));
  }
  await page.close();
}

// lazy opened directly
{
  const { page, messages } = await open('/lazy');
  await attrSet(page, "addonLazy", 30000);
  const lazy = await attr(page, 'addonLazy');
  check('lazy opened directly', caseOk(lazy), lazy);
  if (mode === 'overrides') {
    check('console (/lazy)', messages.length === 0, JSON.stringify(messages));
  }
  await page.close();
}

await browser.close();
console.log(`${mode}: ${failures === 0 ? 'all cases as expected' : failures + ' failure(s)'}`);
process.exit(failures === 0 ? 0 : 1);
