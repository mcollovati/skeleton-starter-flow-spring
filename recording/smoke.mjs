// Smoke check of the demo app: uses each feature once and prints the result.
// Usage: node smoke.mjs [baseUrl]
import { chromium } from 'playwright';

const base = process.argv[2] ?? 'http://localhost:8091';
// CHROME: optional browser path, when the Playwright browser is not installed
const browser = await chromium.launch(process.env.CHROME ? { executablePath: process.env.CHROME } : {});
const page = await browser.newPage({ viewport: { width: 1400, height: 900 } });
page.setDefaultTimeout(8000);
await page.exposeFunction('__cspViolation', (v) => consoleLines.push('CSP ' + v));
await page.addInitScript(() => document.addEventListener('securitypolicyviolation', (e) => window.__cspViolation((e.disposition === 'report' ? '[report-only] ' : '[enforced] ') + e.effectiveDirective + ' ' + (e.blockedURI || '') + ' ' + (e.sourceFile || '').split('/').pop() + ':' + e.lineNumber + ' ' + (e.sample || '').slice(0, 80))));
const consoleLines = [];
page.on('console', (m) => {
  if (['error', 'warning'].includes(m.type())) consoleLines.push(`${m.type()}: ${m.text().slice(0, 300)}`);
});
page.on('close', () => console.log('PAGE CLOSED')); page.on('crash', () => console.log('PAGE CRASHED'));
page.on('pageerror', (e) => consoleLines.push(`pageerror: ${e.message.slice(0, 300)}`));

const results = [];
async function check(name, fn) {
  try {
    const r = await fn();
    console.log(`${r === false ? 'FAIL' : 'ok  '} ${name}${typeof r === 'string' ? ': ' + r : ''}`);
  } catch (e) {
    console.log(`FAIL ${name}: ${e.message.split('\n')[0].slice(0, 200)}`);
  }
}
const text = (sel) => page.locator(sel).first().textContent({ timeout: 5000 });
async function waitText(sel, re) {
  await page.waitForFunction(([s, r]) => new RegExp(r).test(document.querySelector(s)?.textContent ?? ''), [sel, re.source], { timeout: 5000 });
  return text(sel);
}
async function open(path) {
  consoleLines.push(`--- ${path}`);
  await page.goto(base + path, { timeout: 180000 });
  await page.waitForLoadState('networkidle');
  await page.waitForTimeout(500);
}

// Dashboard
await open('/');
await check('chart renders', async () => (await page.locator('#stock-chart svg').count()) > 0);
await check('chart tooltip', async () => {
  await page.locator('#stock-chart .highcharts-point').first().hover();
  return (await page.locator('#stock-chart .highcharts-tooltip').textContent({ timeout: 3000 })).trim();
});
await check('sparkline', async () => (await page.locator('#sparkline').innerHTML()).length > 20 ? 'rendered' : false);
await check('gauge', async () => { await page.click('#raise-gauge'); return waitText('#gauge .acme-gauge-label', /52/); });
await check('badge', async () => { await page.click('#badge-alert'); await page.waitForTimeout(300); return page.locator('#badge').evaluate((e) => getComputedStyle(e).backgroundColor + ' ' + e.style.cssText); });

// Products
await open('/products');
await check('search', async () => { await page.fill('#search', 'abc'); await page.press('#search', 'Enter'); return waitText('#searched', /abc/); });
await check('grid lit renderer', async () => { await page.locator('#grid .product-name').first().click(); return waitText('#selected', /selected/); });
await check('scroll', async () => { await page.click('#to-bottom'); await page.waitForTimeout(300); return String(await page.locator('#list').evaluate((e) => e.scrollTop)); });
await check('outline', async () => { await page.click('#mark-none'); await page.waitForTimeout(300); return page.locator('#list').evaluate((e) => e.style.outline); });
await check('editor shortcut', async () => { await page.fill('#editor-name', 'ed'); await page.press('#editor-name', 'Enter'); return waitText('#editor-saved', /ed/); });
await check('copy box', async () => { await page.click('#select-all'); await page.waitForTimeout(300); return page.evaluate(() => String(window.getSelection())); });
await check('auto save', async () => { await page.locator('#notes input, input#notes, #notes').first().fill('note'); await page.locator('#notes input, input#notes, #notes').first().press('Tab'); await page.waitForTimeout(1500); return text('#auto-saved'); });
await check('copy sku', async () => { await page.click('#copy-sku'); return waitText('#selected', /copied/); });

// Components
await open('/components');
await check('grid component renderer', async () => { await page.locator('#components-grid vaadin-button').first().click(); return waitText('#result', /ordered/); });
await check('combo box', async () => { await page.locator('vaadin-tab', { hasText: 'Fields' }).click(); await page.locator('#combo-box input').fill('Product 7'); await page.waitForTimeout(500); await page.keyboard.press('ArrowDown'); await page.keyboard.press('Enter'); return waitText('#result', /combo/); });
await check('lazy combo box', async () => { await page.locator('#lazy-combo-box input').fill('1042'); await page.waitForTimeout(700); await page.keyboard.press('ArrowDown'); await page.keyboard.press('Enter'); await page.waitForTimeout(1500); await page.keyboard.press('Enter'); const r = await waitText('#result', /lazy/).catch(() => false); await page.keyboard.press('Escape'); return r; });
await check('dialog', async () => { await page.locator('vaadin-tab', { hasText: 'Overlays' }).click(); await page.click('#open-dialog'); await page.click('#dialog-save'); return waitText('#result', /dialog saved/); });
await check('menu bar', async () => { await page.locator('#menu-bar vaadin-menu-bar-button', { hasText: 'File' }).click(); await page.locator('vaadin-menu-bar-item', { hasText: 'Export PDF' }).click(); return waitText('#result', /PDF/); });
await check('confirm dialog', async () => { await page.click('#open-confirm'); await page.locator('vaadin-confirm-dialog vaadin-button[slot="confirm-button"], vaadin-button[slot="confirm-button"]').first().click(); return waitText('#result', /confirmed/); });
await check('notification', async () => { await page.click('#notify'); return (await page.locator('vaadin-notification-card').first().textContent({ timeout: 3000 })).trim(); });
await check('upload', async () => {
  await page.locator('vaadin-tab', { hasText: 'More' }).click();
  await page.locator('#upload input[type=file], vaadin-upload input[type=file]').first().setInputFiles({ name: 'stock.csv', mimeType: 'text/csv', buffer: Buffer.from('sku,stock\nSKU-1,3\n') });
  return waitText('#result', /uploaded/);
});
await check('details', async () => { await page.locator('#details vaadin-details-summary, #details [slot=summary]').first().click(); return waitText('#result', /details/); });

// Reports
await open('/reports');
await check('initializer width', async () => { await page.waitForTimeout(300); return page.locator('#report').evaluate((e) => e.dataset.width ?? ''); });
await check('ctrl+p', async () => { await page.locator('#report').focus(); await page.keyboard.press('Control+p'); await page.waitForTimeout(300); return page.locator('#report').evaluate((e) => e.dataset.printed ?? ''); });
await check('inline onclick', async () => { await page.click('#print'); await page.waitForTimeout(300); return page.evaluate(() => document.body.dataset.printClicked ?? ''); });
await check('language', async () => waitText('#language', /\w/));
await check('escape', async () => { await page.locator('#escape-input').press('Escape'); return waitText('#escaped', /escape/); });
await check('extra script', async () => String(await page.evaluate(() => document.documentElement.dataset.reportExtras ?? 'not loaded')));
await check('external image', async () => String(await page.locator('#external-image').evaluate((e) => e.naturalWidth)));

// Add-ons
await open('/addons');
await check('viritin rich text', async () => text('#rich'));
await check('viritin scroller', async () => { await page.click('#scroll'); return waitText('#scroll-end', /end/); });
await check('viritin storage', async () => { await page.click('#store'); return waitText('#stored', /works/); });
await check('viritin markdown', async () => (await page.locator('#markdown').innerHTML()).includes('<h1') ? 'rendered' : false);
await check('maplibre', async () => (await page.locator('#map canvas').count()) > 0 ? 'canvas' : false);
await check('fullcalendar', async () => (await page.locator('#calendar .fc-daygrid, #calendar table').count()) > 0 ? 'rendered' : false);

// More add-ons
await open('/more-addons');
await check('orgchart', async () => { await page.click('#hire'); await page.waitForTimeout(800); return (await page.locator('#orgchart').textContent()).includes('Mark Brown') ? 'Mark Brown added' : false; });
await check('xterm', async () => { await page.waitForTimeout(800); return (await page.locator('#term').textContent()).includes('Hello from the server') ? 'text shown' : false; });
await check('ckeditor', async () => { await page.click('#ckeditor-set'); await page.waitForTimeout(800); return (await page.locator('#ckeditor').first().textContent()).includes('Hello') ? 'value set' : false; });

// Login and admin
await open('/admin');
await check('login redirect', async () => page.url());
await check('admin login', async () => {
  await page.locator('vaadin-login-form input[name=username]').fill('admin');
  await page.locator('vaadin-login-form input[name=password]').fill('admin');
  await page.locator('vaadin-login-form vaadin-button[slot=submit], vaadin-login-form vaadin-button').first().click();
  return waitText('#admin-user', /admin/);
});

console.log(results.join('\n'));
console.log('\nConsole errors and warnings:\n' + consoleLines.join('\n'));
await browser.close();
