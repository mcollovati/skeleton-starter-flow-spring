// The CSP demo videos. Usage: node videos.mjs <name> [<name>...] | all
import { execSync } from 'node:child_process';
import fs from 'node:fs';
import { Video, diffBody, fileBody, termBody, esc, git, tag, readTime, HERE, REPO } from './lib.mjs';

const FINAL = 'http://localhost:8092';   // step 13, production, strict, policy from Spring Security
const S08 = 'http://localhost:8094';     // step 8 (own code fixed, no add-on fallbacks), production, strict
const S11 = 'http://localhost:8095';     // step 11 (report-only policy, warn mode), production
const S01 = 'http://localhost:8093';     // step 1 (warn mode), development
const DEV = 'http://localhost:8091';     // step 13 in the dev loop, Vite, strict
const B01 = 'http://localhost:8096';     // step 1 code, production, strict (before the own-code fixes)
const B04 = 'http://localhost:8097';     // step 4 code, production, strict (before templates, snippets, charts)
const APP = `${REPO}/app`;
const J = 'app/src/main/java/org/vaadin/example/';
const W = 'acme-widgets/src/main/java/com/acme/widgets/';
const LOGS = `${HERE}/logs`;

const sh = (c) => execSync(c, { encoding: 'utf8', shell: '/bin/bash' });
const headers = (url, names) => sh(`curl -s -D - -o /dev/null ${url}`).split('\r\n')
  .filter((l) => names.some((n) => l.toLowerCase().startsWith(n))).join('\n');
const wrapPolicy = (h) => h.replace(/; /g, ';\n    ');

/** One warning of a log: message, declaration and the stack frames up to the first one in app or add-on code. */
function warning(logFile, matcher, frames = 2) {
  const lines = fs.readFileSync(logFile, 'utf8').split('\n');
  for (let i = 0; i < lines.length; i++) {
    if (!/ (WARN|ERROR) .*(ContentSecurityPolicyViolationReporter|DefaultErrorHandler)/.test(lines[i])) continue;
    let j = i + 1, block = [lines[i].replace(/^\S+\s+(WARN|ERROR) \d+ --- \[[^\]]*\] /, '$1 ')];
    while (j < lines.length && !lines[j].startsWith('com.vaadin.flow.server.ContentSecurityPolicyViolationException') && !/^\S+\s+(WARN|ERROR|INFO)/.test(lines[j])) block.push(lines[j++]);
    const stack = [];
    let k = j + 1;
    while (k < lines.length && !lines[k].startsWith('\tat ')) k++;
    let own = 0;
    while (k < lines.length && lines[k].startsWith('\tat ') && own < frames) {
      const f = lines[k].replace(/ ~\[.*$/, '');
      stack.push(f);
      if (!/com\.vaadin\.|java\.base|jdk\.internal|springframework/.test(f)) own++;
      k++;
    }
    const text = block.join('\n').trim() + '\n\n' + stack.join('\n') + '\n\t...';
    if (matcher.test(text)) return wrapText(text, 150);
  }
  throw new Error('no warning matches ' + matcher);
}
function wrapText(t, n) {
  return t.split('\n').map((l) => { const out = []; while (l.length > n) { let c = l.lastIndexOf(' ', n); if (c < 40) c = n; out.push(l.slice(0, c)); l = '    ' + l.slice(c).trimStart(); } out.push(l); return out.join('\n'); }).join('\n');
}

// ---------------------------------------------------------------- 1
async function v1() {
  const v = new Video('1-components-just-work'); await v.start();
  await v.title('Your Vaadin components already work',
    'A production build with <code>vaadin.contentSecurityPolicy=strict</code>. No <code>unsafe-eval</code>, no <code>unsafe-inline</code> for scripts.');
  await v.slide(termBody('The policy of every page', `$ curl -sI ${FINAL}/components\n\n` + wrapPolicy(headers(`${FINAL}/components`, ['content-security-policy']))),
    { mark: [] });
  await v.say('Every page has a Content Security Policy. Scripts run only with a new nonce for each request.', 4);
  await v.say('The browser blocks eval and new Function. So JavaScript sent as a string can not run.', 4);
  await v.panel(true);
  await v.open(`${FINAL}/components`, 1, 'The box at the top right copies the CSP messages of the browser console.');
  await v.wait(2);
  // the real console message (CDP code may eval, so the string runs from a page timer)
  const logged = new Promise((r) => v.cdp.on('Log.entryAdded', (e) => { if (e.entry.source === 'security') r(e.entry.text); }));
  await v.cdp.send('Log.enable');
  await v.page.evaluate(() => setTimeout("document.title = 'eval ran'", 0));
  const evalError = await logged;
  await v.wait(0.5);
  await v.term('Browser console', '> setTimeout("document.title = \'eval ran\'")\n\n' + evalError.replace(/(.{1,95})(\s|$)/g, '$1\n'));
  await v.say('A check: the browser blocks a string that it would have to compile. The console shows the message, and the box counts it.', 6);
  await v.termHide();
  await v.open(`${FINAL}/components`, 1, 'This view uses many Vaadin components and has no JavaScript of its own.');
  await v.wait(4);
  await v.caption('Grid: sorting, selection, a component column, item details and a context menu');
  await v.click('#components-grid vaadin-grid-sorter >> text=Stock', 1);
  await v.click('#components-grid vaadin-grid-sorter >> text=Stock', 1);
  await v.click(v.page.locator('#components-grid vaadin-checkbox').nth(1), 0.6);
  await v.click(v.page.locator('#components-grid vaadin-checkbox').nth(2), 1);
  await v.click(v.page.locator('#components-grid vaadin-button').first(), 1.2);
  await v.click(v.page.locator('#components-grid vaadin-grid-cell-content', { hasText: /^Product \d+$/ }).nth(1), 1.5);
  const row = await v.point(v.page.locator('#components-grid vaadin-grid-cell-content', { hasText: /^Product \d+$/ }).nth(3));
  await v.page.mouse.click(v.pos.x, v.pos.y, { button: 'right' }); await v.wait(1);
  await v.click('vaadin-context-menu-item >> text=Reorder', 1.2);
  await v.caption('Tree grid and virtual list');
  await v.click(v.page.locator('#tree-grid vaadin-grid-tree-toggle').first(), 1);
  await v.click(v.page.locator('#tree-grid vaadin-grid-cell-content', { hasText: 'North/Aisle 2' }).first(), 1.2);
  await v.point('#virtual-list'); await v.page.mouse.wheel(0, 400); await v.wait(1);

  await v.click('vaadin-tab >> text=Fields', 1);
  await v.caption('Combo boxes (also with lazy loading), date and time pickers, select');
  await v.type('#combo-box input', 'Product 1', 0.8); await v.press('ArrowDown'); await v.press('Enter', 1);
  await v.type('#lazy-combo-box input', '104', 1.2); await v.press('ArrowDown'); await v.press('Enter', 1);
  await v.type('#multi-combo-box input', 'Product 2', 0.8); await v.press('ArrowDown'); await v.press('Enter', 0.6);
  await v.page.keyboard.press('Escape'); await v.wait(0.6);
  await v.click('#date-picker input', 1.5); await v.press('ArrowDown', 0.4); await v.press('ArrowRight', 0.4); await v.press('Enter', 1);
  await v.click('#time-picker input', 1); await v.press('ArrowDown', 0.4); await v.press('ArrowDown', 0.4); await v.press('Enter', 1);
  await v.click('#select', 1); await v.click('vaadin-select-item >> text=East', 1);
  await v.type('#text-field input', 'Acme', 1);

  await v.click('vaadin-tab >> text=Overlays', 1);
  await v.caption('Dialogs, notification, menu bar, popover and tooltip');
  await v.click('#open-dialog', 1); await v.type('vaadin-dialog vaadin-text-field input', ' (new)', 0.6); await v.click('#dialog-save', 1.2);
  await v.click('#open-confirm', 1.2); await v.click('vaadin-button[slot="confirm-button"]', 1.2);
  await v.click('#notify', 1.5);
  await v.click('#menu-bar vaadin-menu-bar-button >> text=File', 1); await v.click('vaadin-menu-bar-item >> text=Export CSV', 1.2);
  await v.click('#popover-target', 1.5); await v.press('Escape', 0.5);
  await v.point('#tooltip-target'); await v.wait(2);

  await v.click('vaadin-tab >> text=More', 1);
  await v.caption('Upload, rich text editor and details');
  const chooser = v.page.waitForEvent('filechooser');
  await v.click('#upload vaadin-button', 0.3);
  await (await chooser).setFiles({ name: 'stock.csv', mimeType: 'text/csv', buffer: Buffer.from('sku,stock\nSKU-1001,37\n') });
  await v.wait(1.5);
  await v.click(v.page.locator('#rich-text-editor .ql-editor, #rich-text-editor [contenteditable]').first(), 0.3);
  await v.page.keyboard.press('End'); await v.page.keyboard.type(' for 25.4', { delay: 70 }); await v.wait(1);
  await v.click(v.page.locator('#details vaadin-details-summary').first(), 1.5);
  await v.say('No violations. The Vaadin components send no JavaScript as strings, so this view needed no change.', 4);
  await v.say('Views with their own JavaScript, and some add-ons, need changes.', 4);
  await v.panel(false);
  await v.stop();
}

// ---------------------------------------------------------------- 2
async function v2() {
  const v = new Video('2-find-the-calls-warn-mode'); await v.start();
  await v.title('Find what needs to change: the warn mode',
    'Turn on <code>warn</code>, use the application once in development mode, and read the server log and the browser console.');
  await v.slide(diffBody('One property', 'step-00', 'step-01', ['app/src/main/resources/application.properties']));
  await v.say('In the warn mode everything still works. The server logs each call that sends JavaScript as a string, and the browser reports what a strict policy would block.', 5);
  await v.open(`${S01}/products`);
  await v.say('The application before the migration, in development mode. Use each view once.', 3);
  await v.click('#to-bottom', 1); await v.click('#to-top', 1);
  await v.click('#mark-low', 1.2);
  const scrollWarning = warning(`${LOGS}/warn-step01.log`, /scrollTop = \$0[\s\S]*ProductsView/, 1);
  const callLine = scrollWarning.match(/ProductsView\.java:(\d+)/)[1];
  await v.slide(termBody('The server log: a call in your own code', scrollWarning, { mark: [/ProductsView\.java/] }));
  await v.say('The warning gives a declaration that you can paste, and how to call it.', 3.5);
  await v.say(`The stack trace leads to the call: ProductsView, line ${callLine}.`, 3);
  await v.slide(termBody('Calls without your code in the stack trace', warning(`${LOGS}/warn-step01.log`, /LitRenderer template/, 0).split('\n\n')[0] + '\n\n'
    + warning(`${LOGS}/warn-step01.log`, /chart option/, 0).split('\n\n')[0]));
  await v.say('A Lit renderer template or a chart function is sent later, with the response. Then the message quotes the JavaScript and names the replacement.', 5);
  await v.slide(termBody('The browser: a report-only policy', `$ curl -sI ${S01}/products\n\n` + wrapPolicy(headers(`${S01}/products`, ['content-security-policy-report-only'])), { mark: [/Report-Only/] }),
    { caption: 'In the warn mode, Vaadin also sends its strict policy as report-only. The browser reports what the policy would block, and blocks nothing.' });
  await v.panel(true);
  await v.open(`${S01}/reports`, 0, 'The box at the top right copies the CSP messages of the browser console.');
  await v.wait(readTime('The box at the top right copies the CSP messages of the browser console.'));
  await act(v, 'The Print button has an inline onclick attribute. The server log does not show it, but the browser reports it.', async () => {
    await v.click('#print', 0); });
  await v.say('The browser also reports the strings that the server logged, as eval, and the external image, IFrame and fonts.', 4.5);
  await v.open(`${S01}/addons`, 0, 'vaadin-fullcalendar compiles JavaScript with eval in its own files. Only the browser can find that.');
  await v.page.locator('#calendar').evaluate((e) => { e.parentElement.style.paddingBottom = '450px'; e.scrollIntoView({ block: 'center', behavior: 'smooth' }); });
  await v.wait(readTime('vaadin-fullcalendar compiles JavaScript with eval in its own files. Only the browser can find that.') + 1);
  await v.panel(false);
  const counts = summary(`${LOGS}/warn-step01.log`);
  await v.slide(`<h2>One pass through the application: ${counts.total} calls logged</h2><div class="cards">
    <div class="card"><h3>Your own code</h3>${counts.own}</div>
    <div class="card"><h3>In-house add-on (acme-widgets)</h3>${counts.inhouse}</div>
    <div class="card"><h3>Published add-ons</h3>${counts.published}</div>
    <div class="card"><h3>Vaadin components</h3><span class="good">0 calls</span> (Grid, ComboBox, Dialog, Upload, ...)<br><br>
      <span class="warn">Not in the server log:</span> inline event handlers, resources from other hosts, and JavaScript that the browser compiles by itself, like <code>eval</code> in an add-on's own files. The browser console shows those.</div></div>`);
  await v.say('Most calls are in your own code and in add-ons. The Vaadin components send none.', 4);
  await v.say('With a policy in Spring Security, Spring sends the report-only header instead. The Spring Security video shows how.', 4.5);
  await v.say('Tip: the compiler deprecation warnings, for example for addEventData(String), are a second list of calls to change.', 4.5);
  await v.stop();
}
function summary(file) {
  const t = fs.readFileSync(file, 'utf8').split('\n');
  const by = {};
  let total = 0, inEx = false;
  for (const l of t) {
    if (l.startsWith('com.vaadin.flow.server.ContentSecurityPolicyViolationException')) { inEx = true; total++; continue; }
    if (inEx && l.startsWith('\tat ') && !/com\.vaadin\.|java\.base|jdk\.internal|springframework|org\.apache|jakarta\./.test(l)) {
      const cls = l.replace(/^\tat /, '').replace(/\(.*$/, '').replace(/\.[^.]+$/, '').replace(/\$.*$/, '');
      by[cls] = (by[cls] || 0) + 1; inEx = false;
    }
  }
  const own = Object.entries(by).filter(([c]) => c.startsWith('org.vaadin.example'));
  const known = Object.values(by).reduce((a, b) => a + b, 0);
  const late = total - known; // Lit templates, chart functions, shortcut locator: no frame of the application
  const fmt = (list) => list.map(([c, n]) => `<code>${c.split('.').pop()}</code> ${n}`).join('<br>');
  const pub = Object.entries(by).filter(([c]) => !c.startsWith('org.vaadin.example') && !c.startsWith('com.acme'));
  const group = {}; for (const [c, n] of pub) { const k = /firitin/.test(c) ? 'flow-viritin' : /velocity|maplibre/.test(c) ? 'maplibre' : /flowingcode/.test(c) ? 'OrgChart, XTerm console' : /ckeditor/.test(c) ? 'CKEditor' : c; group[k] = (group[k] || 0) + n; }
  return {
    total,
    own: fmt(own) + `<br>Sent with the response (Lit template, chart function) ${late}`,
    inhouse: fmt(Object.entries(by).filter(([c]) => c.startsWith('com.acme'))),
    published: Object.entries(group).map(([k, n]) => `${k} ${n}`).join('<br>'),
  };
}

// ---------------------------------------------------------------- 3a
async function v3a() {
  const v = new Video('3a-fix-your-code-executejs'); await v.start();
  await v.title('Fix your own code: executeJs',
    'Declare the JavaScript in a Java interface. It goes into the bundle at build time, so the browser never compiles a string.');
  await v.open(`${B01}/products`, 3.5, 'Before the migration, with the strict mode: the products view fails.');
  await BEFORE_3A(v);
  await v.slide(diffBody('Replace a call to executeJs', 'step-01', 'step-02', [J + 'ScrollJs.java', J + 'ProductsView.java']), { scroll: true, caption: 'The interface has @JsDefinition and extends JsInvokers. Each method has its JavaScript in @JsExpression.' });
  await v.say('The call site uses the class and calls the method with typed parameters.', 3);
  await v.slide(fileBody('A call that returns a value', 'step-02', J + 'PageJs.java', { mark: [18, 19] }));
  await v.say('PendingJavaScriptResult gives the value as JSON. JavaScriptResult<String> converts it to a Java type.', 4);
  await v.say('The call site is: executeJs(PageJs.class).language().then(language::setText).', 4);
  await v.slide(diffBody('Pass changing values as parameters', 'step-02', 'step-03', [J + 'OutlineJs.java', J + 'ProductsView.java']));
  await v.say('Values that change are parameters. Never build them into the JavaScript text.', 3.5);
  await v.slide(diffBody('A connector in a frontend module', 'step-03', 'step-04', [J + 'SparklineConnector.java', 'app/src/main/frontend/sparkline.js', J + 'Sparkline.java']), { scroll: true, caption: 'A connector that used a global variable becomes a module with exports. JsModuleInvokers calls its functions.' });
  await v.panel(true);
  await v.open(`${FINAL}/products`, 1, 'After the fix: a production build with the strict mode.');
  await v.click('#to-bottom', 1); await v.click('#to-top', 1);
  await v.click('#mark-none', 1.2);
  await v.click('#copy-sku', 1.5);
  await v.open(`${FINAL}/`, 0.5, 'The sparkline connector of the dashboard.');
  await v.click('#refresh-trend', 1.2); await v.click('#refresh-trend', 1.5);
  await v.say('The scroll buttons, the outline, the copied value and the sparkline all work. The browser console has no CSP messages.', 3.5);
  await v.panel(false);
  await v.stop();
}

// ---------------------------------------------------------------- 3b
async function v3b() {
  const v = new Video('3b-fix-your-code-templates-snippets'); await v.start();
  await v.title('Fix your own code: templates, snippets, filters and charts',
    'Other APIs that take JavaScript as a string have a typed replacement.');
  await BEFORE_3B(v);
  await v.slide(diffBody('Functions, initializers, dynamic imports', 'step-05', 'step-06', [J + 'ReportSnippets.java', J + 'ReportsView.java']), { scroll: true, caption: 'JsFunction.of, addJsInitializer and addDynamicImport take a snippet from a JsSnippets interface.' });
  await v.say('The inline onclick attribute is replaced too. The warn mode does not log inline handlers: search for setAttribute("on.', 4.5);
  await v.slide(diffBody('Event filter and event data', 'step-06', 'step-07', [J + 'SearchEventJs.java', J + 'ProductsView.java']));
  await v.say('A DOM listener filter is a snippet, and the event data is a plain property path.', 3.5);
  await v.slide(diffBody('Lit renderer template', 'step-04', 'step-05', [J + 'ProductTemplates.java', J + 'ProductsView.java']));
  await v.say('The template is declared once as a CompiledLitTemplate. Functions are called through functions.select.', 4);
  await v.slide(diffBody('Chart functions', 'step-07', 'step-08', [J + 'ChartFormatters.java', J + 'DashboardView.java']));
  await v.say('A chart formatter becomes a ChartFunction. Only the body of the function goes into @JsExpression.', 4);
  await v.panel(true);
  await v.open(`${FINAL}/products`, 0.5, 'After the fix, with the strict mode: search, the Grid template and the shortcut.');
  await v.type('#search', 'tablet', 0.3); await v.press('Enter', 1.2);
  await v.click(v.page.locator('#grid .product-name').nth(2), 1.2);
  await v.type('#editor-name', 'New name', 0.3); await v.press('Enter', 1.2);
  await v.open(`${FINAL}/reports`, 0.5, 'The reports view: its snippets run under the strict mode.');
  await v.wait(readTime('The reports view: its snippets run under the strict mode.') + 1.5);
  await v.caption('Ctrl+P in the report runs the keydown function: it marks the report as printed.');
  await v.click('#report', 1); await v.press('Control+p', 0);
  await v.wait(readTime('Ctrl+P in the report runs the keydown function: it marks the report as printed.'));
  await v.caption('The Print button runs the click handler that replaced the inline onclick: its label changes to "Printed".');
  await v.click('#print', 0);
  await v.wait(readTime('The Print button runs the click handler that replaced the inline onclick: its label changes to "Printed".'));
  await v.caption('The browser language comes from a JavaScriptResult<String>.');
  await v.point('#language'); await v.wait(readTime('The browser language comes from a JavaScriptResult<String>.'));
  await v.open(`${FINAL}/`, 0.5, 'The chart tooltip.');
  await v.point(v.page.locator('#stock-chart .highcharts-point').nth(3)); await v.wait(2);
  await v.say('Everything works, and the browser console has no CSP messages.', 3);
  await v.panel(false);
  await v.stop();
}

// ---------------------------------------------------------------- 4
async function v4() {
  const v = new Video('4-addons-string-fallbacks'); await v.start();
  await v.title('Add-ons that you can not change',
    'An add-on that sends JavaScript as a string fails under the strict mode. <code>@JsStringFallback</code> fixes it from your application.');
  await v.open(`${S08}/more-addons`, 0, 'Strict mode, with no fallbacks for the add-ons: the server refuses the string and the whole view fails.');
  await markText(v, 'ContentSecurityPolicyViolationException', '@JsExpression("this.initializeOrgChart');
  await v.wait(readTime('Strict mode, with no fallbacks for the add-ons: the server refuses the string and the whole view fails.'));
  await v.say('The message has the declaration to paste.', 2.5);
  await v.slide(fileBody('Paste it into an interface with @JsStringFallback', 'step-09', J + 'fallbacks/OrgChartFallbacks.java', { mark: [15, 16] }));
  await v.say('@JsStringFallback: when the add-on sends this exact string, Vaadin runs the declared JavaScript from the bundle.', 4.5);
  await v.slide(diffBody('One interface for each add-on', 'step-08', 'step-09', [J + 'fallbacks/XTermConsoleFallbacks.java', J + 'fallbacks/CkEditorFallbacks.java', J + 'fallbacks/ViritinFallbacks.java']), { scroll: true, caption: 'Collect the strings with the warn mode: each one is logged with a declaration.' });
  await v.panel(true);
  await v.open(`${FINAL}/more-addons`, 0, 'With the fallbacks: OrgChart, the XTerm console and CKEditor work under the strict mode.');
  await v.wait(3);
  await v.click('#hire', 1.5);
  await v.click('#ckeditor-set', 1.2); await v.click('#ckeditor-insert', 1.5);
  await v.point('#term'); await v.wait(1);
  await v.panel(false);
  await v.open(`${FINAL}/addons`, 0, 'flow-viritin and maplibre work too.');
  await v.point('#rich'); await v.wait(1.5);
  await v.point('#map'); await v.wait(Math.max(1.5, readTime('flow-viritin and maplibre work too.') - 1.5));
  await v.panel(true);
  await v.caption('vaadin-fullcalendar stays empty: the browser blocked the eval in its own client code. That is the message in the browser console.');
  // room below the empty calendar, so it can scroll above the caption
  await v.page.locator('#calendar').evaluate((e) => { e.parentElement.style.paddingBottom = '450px'; e.scrollIntoView({ block: 'center', behavior: 'smooth' }); }); await v.wait(1);
  await v.point('#calendar');
  await v.wait(readTime('vaadin-fullcalendar stays empty: the browser blocked the eval in its own client code. That is the message in the browser console.') + 1);
  await v.panel(false);
  await v.slide(`<h2>What a fallback can not fix</h2><ul class="big">
    <li>JavaScript that the add-on's own files compile in the browser, like <code>Function()</code> in vaadin-fullcalendar: it is blocked by the browser.</li>
    <li>A string that changes each time, like the maplibre marker with a new UUID: no fallback can match it.</li>
    <li>For both, only the add-on maintainer can help. Check the add-on's release notes and issue tracker first.</li></ul>`);
  await v.say('For these cases, ask the maintainer for a version that supports a strict policy.', 3.5);
  await v.stop();
}

// ---------------------------------------------------------------- 5
async function v5() {
  const v = new Video('5-your-own-addon'); await v.start();
  await v.title('Make your own add-on compatible',
    'An in-house add-on uses the same tools as your application, and can take JavaScript from the application in a typed way.');
  await v.open(`${S08}/`, 0, 'Before the fix, with the strict mode: the dashboard fails, because the in-house add-on sends strings.');
  await markText(v, 'ContentSecurityPolicyViolationException', '@JsExpression("this.style.backgroundColor = \'gray\'")');
  await v.wait(readTime('Before the fix, with the strict mode: the dashboard fails, because the in-house add-on sends strings.') + 1.5);
  await v.slide(diffBody('Gauge: a connector without global variables or new Function', 'step-09', 'step-10', [W + 'GaugeConnector.java', W + 'Gauge.java', 'acme-widgets/src/main/resources/META-INF/frontend/acme-gauge.js']), { scroll: true, caption: 'The gauge connector is a module. The label format was compiled with new Function. Now it is a JsFunction parameter.' });
  await v.slide(fileBody('The application gives the format as a declared function', 'step-10', J + 'GaugeFormats.java'));
  await v.say('APIs that took JavaScript from the application now take a JsFunction, declared in the application.', 4);
  await v.slide(diffBody('Badge, CopyBox, AutoSaveField', 'step-09', 'step-10', [W + 'WidgetsJs.java', W + 'Badge.java', W + 'CopyBox.java', W + 'AutoSaveField.java', W + 'WidgetsEventJs.java']), { scroll: true, caption: 'The badge color is a parameter. The copy box and the auto-save field use declared JavaScript, a snippet filter and an event data path.' });
  await v.panel(true);
  await v.open(`${FINAL}/`, 0, 'After the fix: a production build with the strict mode. The dashboard uses the in-house add-on.');
  await v.wait(readTime('After the fix: a production build with the strict mode. The dashboard uses the in-house add-on.'));
  await act(v, 'Raise moves the gauge. Its connector module draws it, and the label uses the format function of the application.', async () => {
    await v.click('#raise-gauge', 1); await v.click('#raise-gauge', 0); });
  await act(v, 'Alert and OK change the color of the badge. The color is a parameter now.', async () => {
    await v.click('#badge-alert', 1); await v.click('#badge-ok', 0); });
  await v.open(`${FINAL}/products`, 0.5, '');
  // the copy box and the auto-save field are at the bottom: bring them above the caption
  await v.page.locator('#notes').evaluate((e) => { e.closest('vaadin-vertical-layout').style.paddingBottom = '400px'; e.scrollIntoView({ block: 'center', behavior: 'smooth' }); }); await v.wait(1);
  // the copy box and the auto-save field are at the bottom: bring them above the caption
  await v.page.locator('#notes').evaluate((e) => { e.closest('vaadin-vertical-layout').style.paddingBottom = '400px'; e.scrollIntoView({ block: 'center', behavior: 'smooth' }); }); await v.wait(1);
  await act(v, 'Select all: the copy box selects its text with declared JavaScript.', async () => {
    await v.click('#select-all', 0); });
  await act(v, 'The auto-save field saves while you type, after two characters. It uses a snippet filter and an event data path.', async () => {
    await v.type('#notes', 'restock on Monday', 0); });
  await v.say('The gauge, the badge, the copy box and the auto-save field work under the strict mode. The browser console has no CSP messages.', 3.5);
  await v.say('In development mode the policy is report-only: new Function in the files of an add-on still runs, and the browser console reports it. A production build with the strict mode blocks it.', 5.5);
  await v.panel(false);
  await v.stop();
}

// ---------------------------------------------------------------- 6
async function v6() {
  const v = new Video('6-spring-security'); await v.start();
  await v.title('Spring Security',
    'Spring Security sends the policy, with its own nonce. Vaadin puts that nonce on the scripts of its pages.');
  await v.slide(fileBody('Before: no Content Security Policy', 'step-00', J + 'security/SecurityConfig.java', { from: 22, to: 33, mark: [25, 26, 27] }));
  await v.say('Before the migration, Spring Security sent only X-Frame-Options, which restricts framing.', 3.5);
  await v.say('Nothing stopped a script: the browser ran any inline script and any eval.', 3.5);
  await v.slide(diffBody('First: Vaadin\'s strict policy in Spring Security, report-only', 'step-10', 'step-11', [J + 'security/SecurityConfig.java']), { scroll: true, caption: 'contentSecurityPolicy() of the Vaadin configurer puts Vaadin\'s strict policy into Spring Security.' });
  await v.slide(fileBody('The warn mode makes it report-only', 'step-11', 'app/src/main/resources/application.properties', { mark: [8, 9] }), { caption: 'The application still runs with vaadin.contentSecurityPolicy=warn. So Spring Security sends the policy as report-only: the browser reports what the policy would block. Nothing fails yet.' });
  await v.say('The server logs each JavaScript string. The video “External resources and going live” shows the browser reports.', 4.5);
  await v.say('The policy follows the mode: it is enforced only with the strict mode, in a production build.', 4.5);
  await v.say('Fix what the log and the reports show. Then switch to the strict mode.', 3.5);
  await v.slide(diffBody('Last step: turn on the strict mode', 'step-12', 'step-13', ['app/src/main/resources/application.properties']));
  await v.say('At the end, set the strict mode. Spring Security then enforces the policy. No other change is needed.', 4.5);
  const h1 = headers(`${FINAL}/login`, ['content-security-policy']).match(/nonce-[^']+/)[0];
  const h2 = headers(`${FINAL}/login`, ['content-security-policy']).match(/nonce-[^']+/)[0];
  const scripts = sh(`curl -s ${FINAL}/login | grep -oE '<script[^>]*nonce="[^"]*"' | head -3`);
  await v.slide(termBody('A new nonce for each request', `$ curl -sI ${FINAL}/login   # two times\n\nscript-src '${h1}' 'strict-dynamic'\nscript-src '${h2}' 'strict-dynamic'\n\n$ curl -s ${FINAL}/login | grep '<script'\n\n${scripts}`, { mark: [/nonce/] }));
  await v.say('Spring Security creates the nonce. Vaadin finds it and puts it on its scripts. Vaadin sends no policy of its own.', 4.5);
  await v.panel(true);
  await v.open(`${FINAL}/admin`, 0, 'The login view and the views behind it work under the policy.');
  await v.wait(3);
  await v.type('vaadin-login-form input[name=username]', 'admin', 0.3);
  await v.type('vaadin-login-form input[name=password]', 'admin', 0.3);
  await v.click('vaadin-login-form vaadin-button[slot=submit], vaadin-login-form vaadin-button >> nth=0', 2.5);
  await v.sync();
  await v.say('Logged in as admin. The browser console has no CSP messages.', 2.5);
  await v.slide(`<h2>Good to know</h2><ul class="big">
    <li>Add sources with the customizer: <code>contentSecurityPolicy(policy -&gt; policy.addSources(...))</code></li>
    <li>A request matcher or <code>reportOnly()</code> can leave pages without an enforced policy, and nothing reports it.</li>
    <li>In development mode, the policy is always report-only, also with the strict mode.</li>
    <li>Needs Spring Boot 4.2 / Spring Security 7.2.</li></ul>`, { seconds: 1 });
  await v.say('The second customizer sets the other options of Spring Security, like the request matcher.', 4);
  await v.panel(false);
  await v.stop();
}

// ---------------------------------------------------------------- 7
async function v7() {
  const v = new Video('7-external-resources-and-going-live'); await v.start();
  await v.title('External resources and going live',
    'Use a report-only policy to find what the policy would block. Then allow what you need, enforce, and test a production build.');
  await v.panel(true);
  await v.open(`${S11}/reports`, 0, 'Vaadin\'s strict policy in Spring Security, report-only. The application still works, and the browser reports what the policy would block.');
  await v.wait(readTime('Vaadin\'s strict policy in Spring Security, report-only. The application still works, and the browser reports what the policy would block.'));
  await v.point('#external-image'); await v.wait(1); await v.point('#external-iframe'); await v.wait(1);
  await v.say('Google Fonts, the external image and the OpenStreetMap IFrame are not in the policy.', 3.5);
  await v.say('In development, the warn mode showed the same reports from the first step, before Spring Security sent the policy.', 4.5);
  await v.open(`${S11}/addons`, 2);
  await v.say('maplibre loads its style, tiles and worker from other hosts. And vaadin-fullcalendar uses eval: no source can allow that.', 5);
  await v.slide(diffBody('Allow the sources that you need', 'step-11', 'step-12', [J + 'security/SecurityConfig.java']), { scroll: true, caption: 'Add only the sources that the reports show. Never add unsafe-eval or unsafe-inline for scripts.' });
  await v.slide(diffBody('Then enforce: the strict mode', 'step-12', 'step-13', ['app/src/main/resources/application.properties']));
  await v.say('Then set the strict mode: Spring Security enforces the policy in a production build.', 4);
  await v.open(`${FINAL}/reports`, 0, 'The final production build: the image, the IFrame and the font load. The browser console has no CSP messages.');
  await v.wait(readTime('The final production build: the image, the IFrame and the font load. The browser console has no CSP messages.'));
  await v.open(`${FINAL}/addons`, 0, 'On the add-ons view, only the eval of vaadin-fullcalendar is blocked, as expected.');
  await v.wait(readTime('On the add-ons view, only the eval of vaadin-fullcalendar is blocked, as expected.'));
  await v.slide(`<h2>Before you go live</h2><ul class="big">
    <li>Test a <b>production build</b>: development mode has its own scripts and is not the same.</li>
    <li>Open every view and use every feature, with the browser console open.</li>
    <li>Some blocks show only in a worker's console, not in the page console.</li>
    <li>A block in an add-on can point to the bundle file, not to the add-on.</li>
    <li>Keep the report-only policy for a while in production first, if you can.</li></ul>`, { seconds: 1 });
  await v.say('This is the last step of the migration.', 2.5);
  await v.panel(false);
  await v.stop();
}

// ---------------------------------------------------------------- 8
const DEVF = `${APP}/src/main/java/org/vaadin/example/`;
function devApply(noRestart = false) {
  return sh(`cd ${APP} && .vaadin/vaadin-dev apply${noRestart ? ' --no-restart' : ''} 2>&1 | grep -vE 'WARNING|flags:|launching'`).trim();
}
async function waitUp() { for (let i = 0; i < 120; i++) { try { sh(`curl -sf -o /dev/null ${DEV}/login`); return; } catch (_) { await new Promise((r) => setTimeout(r, 1000)); } } }
async function v8() {
  const products = fs.readFileSync(DEVF + 'ProductsView.java', 'utf8');
  try {
    const v = new Video('8-developer-experience'); await v.start();
    await v.title('Developer experience',
      'Strict mode in development: string JavaScript is refused at the call. Declared JavaScript can be hot-swapped without a restart.');
    // a) new code with a string
    const added = products.replace('        add(copySku);\n', '        add(copySku);\n\n        Button highlight = new Button("Highlight",\n                e -> list.getElement().executeJs("this.style.background = \'lightyellow\'"));\n        highlight.setId("highlight");\n        add(highlight);\n');
    fs.writeFileSync(DEVF + 'ProductsView.java', added);
    await v.slide(termBody('New code that sends JavaScript as a string', added.split('\n').slice(120, 131).join('\n'), { mark: [/executeJs|Highlight/] }));
    await v.caption('New code: a button that calls executeJs with a string.');
    await v.wait(6.5);
    const log = `${APP}/target/devloop/app.log`;
    v.pause();
    const out = devApply();
    await waitUp();
    // after the restart: the new app process starts app.log again
    const off = fs.readFileSync(log, 'utf8').split('\n').length;
    v.resume();
    await v.slide(termBody('$ vaadin-dev apply', out.split('\n').slice(-3).join('\n')));
    await v.wait(2);
    await openApp(v, `${DEV}/products`, '#highlight', 'The new button, in development mode with the strict mode.');
    await v.point('#highlight');
    await v.click('#highlight', 2);
    await v.say('Nothing happens in the browser...', 2.5);
    await v.wait(1);
    const errLog = fs.readFileSync(log, 'utf8').split('\n').slice(off - 1).join('\n');
    fs.writeFileSync(`${LOGS}/dev-strict-error.log`, errLog);
    await v.slide(termBody('...because the server refused the call', warning(`${LOGS}/dev-strict-error.log`, /lightyellow/, 1)));
    await v.say('The server refuses the string at the call, with the same message as the warn mode and a stack trace to the code.', 5);
    // b) the fix
    const fixed = added.replace('e -> list.getElement().executeJs("this.style.background = \'lightyellow\'")', 'e -> list.getElement().executeJs(HighlightJs.class).highlight("lightyellow")');
    fs.writeFileSync(DEVF + 'ProductsView.java', fixed);
    fs.writeFileSync(DEVF + 'HighlightJs.java', 'package org.vaadin.example;\n\nimport com.vaadin.flow.js.JsDefinition;\nimport com.vaadin.flow.js.JsExpression;\nimport com.vaadin.flow.js.JsInvokers;\n\n@JsDefinition\npublic interface HighlightJs extends JsInvokers {\n\n    @JsExpression("this.style.background = $0")\n    void highlight(String color);\n}\n');
    await v.slide(termBody('Paste the declaration and call it', fs.readFileSync(DEVF + 'HighlightJs.java', 'utf8') + '\n// ProductsView\n' + fixed.split('\n').slice(125, 127).join('\n'), { mark: [/JsExpression|HighlightJs.class/] }));
    await v.say('Paste the declaration, give the parameter a type, and call the method.', 3.5);
    v.pause(); const restart = devApply(); await waitUp(); v.resume();
    await v.slide(termBody('$ vaadin-dev apply', restart.split('\n').slice(-2).join('\n')));
    await v.say('This change needs a restart. The dev loop does it by itself, in a few seconds.', 3.5);
    await openApp(v, `${DEV}/products`, '#highlight');
    await v.click('#to-bottom', 0.8);
    await v.click('#highlight', 2);
    await v.say('It works: the server sends only the id of the declared function and the color.', 3.5);
    // c) hot-swap a changed expression without a restart
    await v.type('#search', 'state is kept', 0.8);
    await v.caption('Now change only the JavaScript of the method, and hot-swap the class.');
    const changed = fs.readFileSync(DEVF + 'HighlightJs.java', 'utf8').replace('@JsExpression("this.style.background = $0")', '@JsExpression("this.style.background = $0; this.style.outline = \'3px dashed orange\'")');
    fs.writeFileSync(DEVF + 'HighlightJs.java', changed);
    await v.term('HighlightJs.java', changed.split('\n').slice(9, 11).join('\n'));
    await v.wait(3);
    devApply(true);
    const hs = devApply();
    await v.term('$ vaadin-dev apply', hs);
    await v.wait(4.5);
    await v.termHide();
    await v.click('#highlight', 2);
    await v.say('The new JavaScript runs at once. The page was not reloaded: the search text is still there.', 4);
    await v.say('A hotswap from the IDE uses the same path: the class is redefined, and Vaadin updates the JavaScript.', 4);
    await v.slide(`<h2>Development mode and the strict mode</h2><ul class="big">
      <li>The server refuses string JavaScript at the call, with the message and the stack trace.</li>
      <li>In development mode, the policy is report-only, also when Spring Security sends it. The browser console shows what it would block.</li>
      <li>The policy is enforced only in a production build with the strict mode.</li>
      <li>Always do the last test in a production build.</li></ul>`, { seconds: 7 });
    await v.say('These are the main points for development.', 2.5);
    await v.stop();
  } finally {
    fs.writeFileSync(DEVF + 'ProductsView.java', products);
    try { fs.unlinkSync(DEVF + 'HighlightJs.java'); } catch (_) {}
    devApply(); await waitUp();
  }
}

/** Highlights text on the error page, so the viewer finds the refused JavaScript. */
/** Shows the caption, runs the action, and keeps the caption until it can be read. */
async function act(v, caption, action) {
  await v.caption(caption);
  const t = Date.now();
  await action();
  await v.wait(Math.max(1.5, readTime(caption) - (Date.now() - t) / 1000));
}

async function markText(v, ...needles) {
  await v.page.evaluate((ns) => {
    document.body.style.cssText += ';font:600 21px/1.55 Liberation Sans,sans-serif;padding:30px 40px;max-width:1450px';
    for (const n of ns) {
      const w = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT); let t;
      while ((t = w.nextNode())) {
        const i = t.data.indexOf(n); if (i < 0) continue;
        const r = document.createRange(); r.setStart(t, i); r.setEnd(t, i + n.length);
        const m = document.createElement('mark'); m.style.cssText = 'background:#ffe08a;padding:1px 2px'; r.surroundContents(m); break;
      }
    }
  }, needles);
}
async function BEFORE_3A(v) {
  await markText(v, 'ContentSecurityPolicyViolationException', '@JsExpression("return (event.key === \'Enter\');")');
  await v.say('The view sends many strings. The server refuses the first one, and the whole view fails.', 4);
  await v.say('This video fixes the executeJs calls.', 2.5);
}
async function BEFORE_3B(v) {
  await v.open(`${B04}/reports`, 0, 'Before the fix, with the strict mode: the reports view fails. The executeJs calls are fixed already, but not the initializer.');
  await markText(v, 'ContentSecurityPolicyViolationException', '@JsExpression("const observer = new ResizeObserver');
  await v.wait(readTime('Before the fix, with the strict mode: the reports view fails. The executeJs calls are fixed already, but not the initializer.') + 1);
}

async function openApp(v, url, selector, caption = '') {
  for (let i = 0; i < 5; i++) {
    await v.open(url, 2, caption);
    if (await v.page.locator(selector).count()) return;
    await v.wait(3);
  }
  throw new Error('app not ready: ' + url);
}

const all = { v1, v2, v3a, v3b, v4, v5, v6, v7, v8 };
const names = process.argv.slice(2);
for (const n of (names[0] === 'all' ? Object.keys(all) : names)) { console.log('recording', n); await all[n](); }
