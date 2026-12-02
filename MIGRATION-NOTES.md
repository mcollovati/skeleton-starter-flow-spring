# Notes on the migration guide

Guide: `articles/building-apps/security/strict-content-security-policy.adoc` in
[vaadin/docs#6789](https://github.com/vaadin/docs/pull/6789), head `83d29e54e0`.
Vaadin 25.4-SNAPSHOT of 2026-12-02.

Each step below is one `migration:` commit. "Gap" is something the guide gets
wrong or leaves out; "OK" is a part of the guide that worked as written.

The check was done headless: a Playwright script (kept out of the repository)
opens each view, uses each feature and reads the result from the page, and
collects the browser console. Before the migration all 30 features work, in
development and in production mode.

## Result

29 of 30 features work in production under `contentSecurityPolicy=strict`.
vaadin-fullcalendar 8.0.x stays blocked (its client compiles callbacks with
`Function()`), and the maplibre marker had to go (its string has a new UUID
each time). Both are cases the guide says only the add-on maintainers can
fix.

## Gaps, most important first

| # | Where in the guide | Gap |
|---|---|---|
| G6 | Call Functions of Frontend Modules | Does not say the module must **export** the functions; a global-object connector builds fine and fails in the browser (`this.init is not a function`) |
| G9 | Replace String JavaScript (table, `addDynamicImport`) | `import('/served/url.js')` worked as a string but **fails the bundle build** once declared; in dev mode the error page names only the Vite error |
| G12 | Find the Calls / Handle Add-Ons | Strings with ids (UUIDs) are not flagged after one or three uses; the reader pastes a fallback that never matches. Under `strict` the whole view fails (G21) |
| G1 | Find the Calls | Chart and `LitRenderer` warnings have no frame of the application, no JavaScript text and no hint of the replacement |
| G2 | Find the Calls | `setShortcutListenOnElement` is logged as `JsFunction.of` from Flow internals, with a method named `uidlWriterEncodeChanges()` |
| G17 | Allow External Resources | `addSources()` on a directive the default policy lacks (`frame-src`) drops the `default-src 'self'` fallback |
| G10 | Replace String JavaScript | Inline `on…` attributes in the application's own code are not covered and not logged |
| G20 | Handle Add-Ons / Switch | A browser-side block points to `vaadin-theme-<hash>.js`, not to the add-on |
| G15 | Make Add-Ons Compatible | Add-on APIs that take JavaScript from the application (formatters, callbacks) are not covered; a `JsFunction` parameter works |
| G16 | Make Add-Ons Compatible | `strict` in a development-mode test app does not catch `new Function` in the connector |
| G19 | Allow External Resources | Removing the old header before switching to `strict` leaves a deployable state with no policy at all |
| G23 | Allow External Resources | Says a Spring Security policy is not applied to the page; since vaadin/flow#27471 Vaadin uses the Spring Security header and its nonce |
| G18 | Allow External Resources | A filter's own directives (`frame-ancestors`) have no place given to move to |
| G3 | Replace String JavaScript (table) | `addEventData(String)` with a property path is not logged (and works); only the deprecation warning finds it |
| G21 | Handle Add-Ons | Does not say that an unsupported add-on call fails the whole view under `strict` |
| G4 | Replace a Call to executeJs | No example of a call that returns a value |
| G5 | Find the Calls | "Ready to paste" declarations need renaming and parameter types |
| G7 | Call Functions of Frontend Modules | Does not say whether to keep the `@JsModule` of the connector (removing it works) |
| G11 | Replace String JavaScript (table) | `withArguments` → `@JsFunctionParameterNames` not mentioned |
| G13 | Handle Add-Ons | No way given to check whether a newer add-on version is ready (release notes, docs and issue tracker first, then the `warn` run) |
| G14 | Handle Add-Ons | An add-on with no warnings is not known to be safe |
| G8 | Declare Lit Renderer Templates | `${select}` → `${functions.select}` deserves a before/after |
| G22 | Switch to the Strict Mode | Worker blocks show only in the worker's console |

Not exercised: `MenuItemBase.executeJsWhenAttached()`, a `JsInvokers` method
without `@JsExpression`, `@JsDefinitionImport` on a `JsInvokers` interface,
`@Uses` for definitions reached only through reflection, Spring Security, and
the manual nonce approach.

## Step 1: Find the calls with the warn mode

`vaadin.contentSecurityPolicy=warn` in `application.properties`, every view
used once in development mode. All 30 features still work. 32 warnings; the
message and the first frames of each are in
[migration-logs/01-warn.txt](migration-logs/01-warn.txt).

OK:

- Every `executeJs(String)` call, in the application, the in-house add-on and
  the published add-ons, is logged with a declaration ready to paste and the
  stack trace leads to the call.
- `JsFunction.of`, `addJsInitializer(String)`, `addDynamicImport(String)` and
  `setFilter(String)` are logged with a declaration.
- Not logged, as the guide says: `new Function` in the add-on's
  `acme-gauge.js`, the inline `onclick` attribute, the external image, IFrame
  and Google Fonts stylesheet.
- The badge, which sends three different colors from one call site, is logged
  three times without the "changing values" note (fewer than five strings).

Gaps:

- **G1. Chart and `LitRenderer` warnings do not lead to the code.** The guide
  says the stack trace "leads to the code that called it". For
  `Tooltip.setFormatter(String)` (#5) and `LitRenderer.of(String)` (#12) the
  trace starts at `StringFunctionReporter.report` / `LitRenderer.setElementRenderer`
  and runs through framework code only (before-client-response and attach
  handling): no frame of `DashboardView` or `ProductsView`. The message has no
  JavaScript text, no name of the option or template, and no hint of the
  replacement. With several charts or grids, the reader has to search the code
  for `setFormatter(`/`LitRenderer.of(` by hand. The guide should say so, and
  name the first frame as the hint (`charts.StringFunctionReporter` = a chart
  option, `LitRenderer.setElementRenderer` = a Lit template).
- **G2. `Shortcuts.setShortcutListenOnElement(String, …)` is logged as a
  `JsFunction.of` call from inside Flow** (#13). The trace starts at
  `ShortcutRegistration.toLocatorFunction`, runs before the client response,
  and has no frame of `ProductsView`. The suggested method name is
  `uidlWriterEncodeChanges()` and the suggested fix is
  `JsSnippets.of(YourFunctions.class).uidlWriterEncodeChanges()` "instead of
  from the string", but the application never calls `JsFunction.of`. The
  expression is also wrapped as `return (this.querySelector('input'));`. The
  guide's table row for this API is right, but nothing in the log points to
  it; the guide could say that a warning whose trace starts in
  `ShortcutRegistration` comes from `setShortcutListenOnElement`.
- **G3. `addEventData(String)` with a property path is not logged.** The
  search field and `AutoSaveField` call `addEventData("event.target.value")`.
  Flow sends a plain path without compiling it, so there is no warning and it
  works under the policy. The guide's table lists `addEventData(String)` as an
  API to replace without saying that only expressions are a problem, so a
  reader expects a warning for it. It is deprecated since 25.4, so the compiler
  warning is the only way to find it. The guide could say that the compiler's
  deprecation warnings (also for `setShortcutListenOnElement`) are a second
  list of calls to change.

## Step 2: Replace a call to executeJs

`ScrollJs` (the guide's example, for the "back to top" list) and `PageJs` (the
two `Page.executeJs` calls, which read a result). Works after a Spring
DevTools restart in development mode; the three calls are no longer logged.

OK: the example in "Replace a Call to executeJs" works as written.

Gaps:

- **G4. No example of a call that returns a value.** The guide only shows a
  `void` method. Two of the application's calls read the result with
  `.then(String.class, …)`. The warning's suggestion helps
  (`PendingJavaScriptResult`), but the guide does not say which return types
  are allowed or how to get the result. One sentence and the return type in
  the example would do.
- **G5. The pasted declarations need editing, which the guide does not say.**
  Every suggestion is named after the call site (`productsViewNew`,
  `reportsViewOnAttach`), every parameter is `Object arg0`, and every method
  returns `PendingJavaScriptResult`. The guide says "ready to paste"; it could
  say that you rename the method and give the parameters real types.

## Step 3: Pass changing values as parameters

`OutlineJs.setOutlineColor(String)` replaces the outline color that was built
into the string. Works as the guide describes.

OK, no gap. (The warn log did not mark this call as "changing values",
because it only sent two strings; the reader has to spot the concatenation in
the code, which is easy here.)

## Step 4: Call functions of frontend modules

The sparkline connector (`sparkline.js`) was reached through
`window.Acme.sparkline`, with `init` on attach and `update` on refresh.
`update` depends on `init`, so following the guide it is now
`SparklineConnector extends JsModuleInvokers`, called with
`Page.executeModuleJs(Class)` from the attach handler, as in the guide's
example. Works in development mode.

Gaps:

- **G6. The guide does not say that the module has to export the
  functions.** It says `@JsDefinitionImport` "imports what the module exports
  … so the module doesn't need to set a global variable", but the connector
  in the example exports nothing: it is a global object. Following the guide
  without touching `sparkline.js` compiles and builds, and fails only in the
  browser console: `this.init is not a function` /
  `this.update is not a function`. The guide should say: turn the functions of
  the global object into named exports. Also worth a word: methods of the old
  object that call each other through `this` (`this.update(...)` inside
  `init`) must call the function directly (or keep working only because
  `this` is the module namespace in a `JsModuleInvokers` call, but not in a
  `@JsDefinitionImport` expression on `JsInvokers`).
- **G7. The guide does not say what to do with the `@JsModule` that loaded the
  connector.** The component had `@JsModule("./sparkline.js")`. Removing it
  works (the module is loaded with the view, as the guide says for
  `JsModuleInvokers`). Keeping it also works. One sentence would remove the
  doubt.

## Step 5: Declare Lit renderer templates

`ProductTemplates.name()` returns a `CompiledLitTemplate`, as in the guide's
example, and the Grid column uses `LitRenderer.of(TEMPLATES.name())`. Clicking
a name still calls `select`. The warning is gone.

OK: the example works as written, including `${functions.select}` and
`${item.name}`.

Gap:

- **G8. The guide's sentence on the template function is hard to follow
  without the old template next to it.** The change from `${select}` to
  `${functions.select}` is the one thing a reader copying the old template
  misses (checked: with `${select}` the column renders nothing and the
  console says `select is not defined`); it is in the text, but a "before → after" of the template line,
  as in the executeJs example, would make it stand out. Minor.

## Step 6a: Snippets (JsFunction.of, addJsInitializer, addDynamicImport, shortcut locator, inline handler)

`ReportSnippets` (width initializer, Ctrl+P listener, dynamic import, print
button listener) and `EditorSnippets` (shortcut locator), as the table says.
All work; the warnings are gone.

OK: the table rows for `JsFunction.of()`, `addJsInitializer(String)` and
`setShortcutListenOnElement(String, Component)` work as written; the
shortcut row's note that the function needs `return` matters, because the old
string was an expression (`this.querySelector('input')`) without one.

Gaps:

- **G9. A dynamic import of a URL that the server serves breaks the build
  once it is declared.** The old call was
  `addDynamicImport("return import('/js/report-extras.js')")`, a file in
  `META-INF/resources/js`. The same expression in a `JsSnippets` method is
  now bundled code, so Vite resolves the import at build time and fails:
  `[UNRESOLVED_IMPORT] Could not resolve '/js/report-extras.js' in
  src/main/frontend/generated/vaadin-js-definitions.js`. In development mode
  the dev bundle build fails when the application starts or after a DevTools
  restart. A new request then gets a page with the Vite error (it says "The
  Vite dev server failed to start" and shows the terminal color codes as
  text); a page that was already open stays as it was and does not reload.
  (An earlier note here said the page hangs; a retest on 2026-12-02 showed
  the error page.)
  The guide's table only links to "Dynamic Imports", which says to use a
  `Frontend/` path, but not that a served URL no longer works. Moving the
  file to `src/main/frontend` and importing `Frontend/report-extras.js` works.
  The guide should say this, since it is a migration-only problem: the string
  form never went through the bundler. (Not tried: `/* @vite-ignore */`.)
- **G10. Inline event handlers in your own code are not covered in "Replace
  String JavaScript".** The print button had
  `setAttribute("onclick", "…")`. The guide mentions inline handlers only for
  add-on frontend files and in the add-on maintainers' list, and the `warn`
  mode does not log them, so the application developer finds them only in the
  last step, in the browser console of the production build. The replacement
  (an initializer snippet that adds a listener and returns the cleanup, or a
  server-side listener) is not shown. A table row, "`setAttribute("on…", …)`
  → `addJsInitializer(JsFunction)` that adds a listener", and a hint to search
  the code for `setAttribute("on` would help.
- **G11. `withArguments` is not mentioned.** The Ctrl+P listener was
  `JsFunction.of(…).withArguments("event")`. The declared method needs
  `@JsFunctionParameterNames("event")`. The warning says so; the guide's table
  row does not. Minor, since the reference page it links covers it.

## Step 6b: Listener filter and event data

The search box uses `setFilterExpression(JsSnippets.of(SearchEventJs.class).enterKey())`
and `addEventDataPath("event.target.value")`. The event data is still read
with `getEventData().get("event.target.value")`. Works; the warning is gone.

OK, no new gap (see G3 for `addEventData(String)` not being logged).

## Step 6c: Chart functions

The tooltip formatter `"function() { return this.x + …; }"` becomes
`ChartFormatters.unitsTooltip()` (a `ChartFunction`) set with
`setFormatterFunction()`, following the Charts page the guide links to. Same
tooltip text; the warning is gone.

OK. The Charts page says the expression is the body of the function, so the
`function() { … }` wrapper of the old string has to go; that is clear there.
Finding the chart was the hard part (G1).

After this step, the own code of the application sends no string JavaScript.
The remaining warnings all come from add-ons.

## Step 7: Handle add-ons (published)

Newer versions first, as the guide says: flow-viritin 3.10.0 and
vaadin-fullcalendar 8.0.1 exist, but neither jar references
`com.vaadin.flow.js.JsDefinition`, so neither is ready; the versions stay.

`fallbacks/ViritinFallbacks` (7 strings) and `fallbacks/MapLibreFallbacks`
(map setup and one marker) are pasted from the warnings, with
`@JsStringFallback`, as the guide shows. After a restart the viritin and the
map setup calls are no longer logged, and all 30 features work in `warn`
mode. vaadin-fullcalendar logs nothing at all in `warn` mode.

OK: the fallback example works for constant strings, also for viritin's
`MarkdownMessage` string that uses the element as `$0` without arguments, and
for `WebStorage`, which goes through `Page.executeJs`. The fallback
interfaces are not referenced by any route and are still found (development
bundle; production checked in step 10).

Gaps:

- **G12. The "changing values" note does not appear when you follow the
  guide's own instructions.** maplibre's marker string contains a new UUID
  each time (`component.markers['4a733491-…']`). The guide says to "use every
  view and feature … so that each call runs at least once", and that the
  message says so when a call site sends five or more strings. After using
  the view once or three times, the message has no such note; the
  declaration looks like any other and is ready to paste. The pasted
  fallback for the marker never matches again (the call is logged again with
  a new UUID after the restart). The guide should tell the reader to look for
  ids, counters, coordinates or user data in the pasted string, and to use a
  view more than once (or restart and check that a warning does not come
  back) before trusting a fallback.
- **G13. "Check whether a newer version supports a strict Content Security
  Policy" gives no way to check.** The guide could list the ways, in order:
  first the add-on's release notes, changelog, documentation or issue tracker, where a
  maintainer would say so; then, to confirm, upgrade and repeat the `warn`
  run (and the production test for code that runs only in the browser, see
  G14). Example: vaadin-fullcalendar closed "Make new
  strict CSP work with JsCallback" (stefanuebe/vaadin-fullcalendar#479) and
  merged it on master after 8.0.1 (checked 2026-12-02), so the next release
  should fix the `Function()` block, but the 8.0.1 release notes say nothing
  yet. flow-viritin 3.10.0 has no GitHub release notes, and its repository
  does not mention a Content Security Policy. In this exercise the JARs were
  also checked: neither newer version references
  `com.vaadin.flow.js.JsDefinition`. That check is not reliable on its own:
  an add-on can also become ready by dropping its string JavaScript without
  declaring anything.
- **G14. A browser-only add-on is invisible until the last step.**
  vaadin-fullcalendar logs nothing in `warn` mode. The guide does say that
  `warn` cannot see `eval()`/`new Function` in frontend files, but under
  "Handle Add-Ons" the reader is told to act "when the stack trace of a logged
  call leads into an add-on". A sentence that an add-on with no warnings is
  not yet known to be safe would set the right expectation.

## Step 8: Make the in-house add-on compatible

`acme-widgets` is the team's own add-on, so "Make Add-Ons Compatible"
applies:

- `Badge` (color in the string) and `CopyBox` call `WidgetsJs` (a
  `JsInvokers` in the add-on JAR), with the color as a parameter.
- `AutoSaveField` uses `setFilterExpression` with `WidgetsEventJs` and
  `addEventDataPath`.
- The gauge connector `acme-gauge.js` (in `META-INF/frontend` of the JAR)
  exports `init` and `setValue`, called through `GaugeConnector extends
  JsModuleInvokers` with `@JsDefinitionImport(from = "./acme-gauge.js")`; the
  `@JsModule` is removed.
- The label format was a JavaScript expression from the application, compiled
  with `new Function` in the connector. It is now a `JsFunction` that the
  application declares in its own `JsSnippets` (`GaugeFormats.percent()`) and
  passes to `Gauge.setLabelFormatter(JsFunction)`. The old
  `setLabelFormat(String)` is deprecated and builds a `JsFunction.of`, so
  `warn`/`strict` report it.

All 30 features work in development mode; only the maplibre marker (G12) is
still logged.

OK: declared interfaces in the add-on JAR are found by the application's
build; a connector module in `META-INF/frontend` resolves with `./`; an
element and a declared `JsFunction` can be passed to a `JsModuleInvokers`
method.

Gaps:

- **G15. Add-on APIs that take JavaScript from the application are not
  covered.** The guide tells maintainers to pass changing values as
  parameters, but some add-on APIs take code (a formatter, a callback, a
  renderer) as a string from the application, like Charts did. The way out
  is to take a `JsFunction` (or a typed `JsSnippet`) that the application
  declares in its own `JsSnippets` interface, which works across JARs; the
  guide could say so and point to `ChartFunction` as the model. It also does
  not say what to do with the old string API (keep it, deprecated, so that
  `warn` finds its callers).
- **G16. "To test the add-on, set `contentSecurityPolicy` to `strict` in its
  test application" does not catch `new Function` in the connector.** The
  `strict` mode throws only for string APIs on the server. The connector's
  `new Function` runs fine in development mode, because Vaadin sends the
  policy only in production mode. The guide says to run browser tests against
  a production build, but the sentence before it reads as if `strict` in
  development mode were enough for the Java side and the frontend files alike.

## Step 9: Allow external resources

`CspConfiguration` adds, in an `IndexHtmlRequestListener` as in
the reference page: the Google Fonts stylesheet and fonts, the external image,
the OpenStreetMap IFrame, maplibre's style/tile host, and `frame-ancestors
'self'`. `SecurityHeadersFilter` no longer sets `Content-Security-Policy`.
Checked in step 10.

Gaps:

- **G17. Adding a directive that the default policy does not have drops the
  `default-src` fallback.** `addSources()` creates a missing directive with
  only the given sources. The default policy has no `frame-src`, so frames
  fall back to `default-src 'self'`; `addSources("frame-src",
  "https://www.openstreetmap.org")` alone would block same-origin frames. The
  guide names the IFrame case but its only example is `connect-src`, which
  exists. Say: for a directive not in the default policy (`frame-src`,
  `media-src`, `manifest-src`, `child-src`), add `'self'` too if the page
  needs it.
- **G18. Your own CSP directives have nowhere to go.** The guide says to
  remove any other code that sets the header. The application's filter set
  `frame-ancestors 'self'`. One sentence that the same
  listener is the place for directives such as `frame-ancestors` or
  `upgrade-insecure-requests` would cover filters and reverse proxies too.
- **G23. The Spring Security sentence is out of date.** The guide says: "A
  policy that Spring Security sends doesn't fail the request, but isn't
  applied to the page either", and links to the reference page "for how to
  move its directives". Since vaadin/flow#27471 (merged 2026-12-02, after
  the guide head `83d29e54e0`), when Spring Security configures the
  `Content-Security-Policy` header, Vaadin uses that header and its nonce
  for the page. The directives stay in the Spring Security configuration, so
  there is nothing to move, and "Vaadin has to be the only code that sets the
  header" is not true for Spring Security either. Not tested in this
  exercise: the application does not use Spring Security.
- **G19. The order of the steps leaves a gap.** This step says to remove the
  other header now, but `getContentSecurityPolicy()` is `null` until the mode
  is `strict`, so a build deployed between this step and step 10 sends no
  `frame-ancestors` at all. Either move the removal into "Switch to the
  Strict Mode", or say that both changes go out together.

## Step 10: Switch to the strict mode and test a production build

`vaadin.contentSecurityPolicy=strict`.

Development mode: the `/addons` view fails as a whole (navigation error page)
because maplibre's marker string (new UUID each time, G12) throws
`ContentSecurityPolicyViolationException` in the view constructor. As the
guide says, only the maintainers can fix it; the application drops the
`addMarker` call and its useless fallback. Then all 30 features work (no
policy is sent in development mode).

Production build (`java -jar`): the browser console showed

- the external image redirects to `fastly.picsum.photos`, which needs its own
  `img-src` source;
- maplibre loads its stylesheet from `unpkg.com` (`style-src`) and its worker
  from `unpkg.com` and `blob:` (`worker-src`);
- vaadin-fullcalendar: `Evaluating a string as JavaScript violates … script-src`.
  Its client compiles server-sent callbacks with `Function('return ' + …)`.
  Not fixable by the application, as the guide says.

After adding the sources, **29 of 30 features work in production under the
strict policy**; only vaadin-fullcalendar does not render. Per the guide, the
application cannot use the `strict` mode until vaadin-fullcalendar is fixed
(or replaced, or the manual approach is used).

OK:

- A `Content-Security-Policy` header from the old filter makes the page fail
  in production, as the guide says (checked by putting the header back
  temporarily): HTTP 500 and `The response already has a
  Content-Security-Policy header, but the 'contentSecurityPolicy=strict'
  setting requires Vaadin to send its own policy. Remove the code that sets
  the header, and adjust the policy through
  IndexHtmlResponse.getContentSecurityPolicy() …`. Clear message.
- The optimized production bundle has all declared JavaScript: the
  `@JsStringFallback` interfaces, which no route references, the add-on's
  definitions, the `JsModuleInvokers` connectors without `@JsModule` (G7), the
  app-declared formatter passed into the add-on, the Lit template, the chart
  function, the `Frontend/` dynamic import.
- The `@DomEvent` filter needed no change, as the guide says.

Gaps:

- **G20. A browser-side block in an add-on does not name the add-on.** The
  console error for vaadin-fullcalendar points to
  `VAADIN/build/vaadin-theme-<hash>.js`, line 2130 of a minified chunk (the
  add-on's frontend code is bundled into it; the file is served from a `.br`
  file). The guide says to report it to the maintainers "with the error in
  the browser console", but the reader first has to find which add-on it is:
  in practice by the view where it happens, or by searching the chunk. A hint
  would help (for example: the view and component that fail; development
  mode does not show it because no policy is sent there).
- **G21. The guide does not say how an unsupported add-on call fails under
  `strict`.** The exception is thrown where the add-on makes the call, here
  in a view constructor, so the whole view fails to open, not only the
  marker. Worth one sentence in "Handle Add-Ons", next to "Until the add-on is
  fixed, the application can't use the strict mode". The `strict` exception
  also still offers the paste-ready `@JsStringFallback` for that string,
  which cannot work (G12).
- **G22. Some blocks are only in a worker's console.** maplibre's worker was
  blocked by `worker-src`; the message is logged in the worker's context. The
  DevTools console shows it, but a test that collects the page's console
  messages (as "Keep the `strict` mode in the tests" suggests) does not, and
  the page only logs `Worker failed to load`. Minor.
