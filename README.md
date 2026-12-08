# Strict CSP demo: migrate a real application

Branch `demo/csp-migration`. A demo of the strict Content Security Policy
(CSP) support of Vaadin 25.4, for short videos. An application that is not
ready for a strict policy is migrated step by step. Each step is one commit
with a `migration:` subject and a tag `demo/step-NN-<name>`, so you can check
out any step and run it.

The application is based on the exercise of
[vaadin/docs#6789](https://github.com/vaadin/docs/pull/6789) (branch
`repro/strict-csp-migration-guide`), with more of what a real application
has: many Vaadin components, Spring Security with a login view, and more
add-ons from the Vaadin Directory.

Vaadin 25.4-SNAPSHOT (the 25.4 branch, tested 2026-12-04, development mode
again 2026-12-07 with vaadin/flow#27612 and #27629). Charts needs a Vaadin
license for the production build.

## Modules

- `acme-widgets`: an in-house add-on that the team can change (`Gauge` with a
  connector reached through a global variable and a label format compiled
  with `new Function`, `Badge` with a color built into the string, `CopyBox`,
  `AutoSaveField` with a string filter and event data).
- `app`: the application. Its own string JavaScript, Spring Security, and six
  published add-ons: flow-viritin 3.9.1, maplibre 2.1.1, vaadin-fullcalendar
  8.0.0, OrgChart 5.4.0, XTerm console 3.3.0 and CKEditor 6.1.0.

## Views

| View | What it shows |
|---|---|
| `/` Dashboard | Chart with a tooltip formatter, own sparkline connector, gauge and badge of the in-house add-on |
| `/products` | Search with a listener filter, Grid with a Lit renderer, `executeJs` calls, a shortcut, in-house add-on fields |
| `/components` | Vaadin components with no JavaScript of the application: Grid (sorting, selection, component column, details, context menu), TreeGrid, VirtualList, ComboBox (also lazy), MultiSelectComboBox, date and time pickers, Select, Dialog, ConfirmDialog, Notification, MenuBar, Popover, Tooltip, Upload, RichTextEditor, Details. **No change was needed here.** |
| `/reports` | Initializer, `JsFunction.of`, inline `onclick`, dynamic import, external image and IFrame |
| `/addons` | flow-viritin, maplibre, vaadin-fullcalendar |
| `/more-addons` | OrgChart, XTerm console, CKEditor |
| `/initializers` | Checks of vaadin/flow#27771: module calls as element JavaScript initializers (see below) |
| `/admin` | Needs a login (`admin` / `admin`) |

## Steps

| Tag | Step |
|---|---|
| `demo/step-00-before` | The application before the migration. Spring Security sends `X-Frame-Options`, and no Content Security Policy |
| `demo/step-01-warn` | `vaadin.contentSecurityPolicy=warn`: every string call is logged with a declaration to paste, and Vaadin sends its strict policy as report-only, so the browser reports what it would block |
| `demo/step-02-replace-executejs` | `executeJs(String)` → `@JsDefinition` interfaces that extend `JsInvokers` |
| `demo/step-03-parameters` | Changing values as parameters, not in the string |
| `demo/step-04-module-invokers` | A connector with a global variable → a module with exports and `JsModuleInvokers` |
| `demo/step-05-lit-templates` | `LitRenderer.of(String)` → `CompiledLitTemplate` |
| `demo/step-06-snippets` | `JsFunction.of`, `addJsInitializer`, `addDynamicImport`, shortcut locator, inline `onclick` → `JsSnippets` |
| `demo/step-07-filter-event-data` | Listener filter as a snippet, event data as a property path |
| `demo/step-08-chart-function` | Chart formatter → `ChartFunction` |
| `demo/step-09-addon-fallbacks` | `@JsStringFallback` interfaces for the published add-ons |
| `demo/step-10-inhouse-addon` | The in-house add-on made compatible |
| `demo/step-11-spring-security-report-only` | Vaadin's strict policy in Spring Security (`contentSecurityPolicy()`), report-only |
| `demo/step-12-external-resources` | The sources that the reports showed (fonts, image, IFrame, maplibre) |
| `demo/step-13-strict` | `strict` mode, policy enforced |

## Results (25.4-SNAPSHOT)

A Playwright check uses 40 features once and collects the browser's
`securitypolicyviolation` events.

| State | Result |
|---|---|
| Step 0, development mode | 40 of 40 work |
| Step 1, development mode, `warn` (2026-12-07) | 40 of 40 work; 34 calls logged, none from `/components`; the browser reports the string calls (as `eval`), the inline `onclick`, fonts, image, IFrame, maplibre and fullcalendar's `eval`, and nothing from Vaadin's own code |
| Step 11, production, `warn` + report-only policy | 40 of 40 work; the browser reports fonts, image, IFrame, maplibre and fullcalendar's `eval` |
| Step 13, production, `strict` + enforced policy | **39 of 40 work**; only vaadin-fullcalendar fails |
| Step 13, dev loop with Vite, `strict` + enforced policy (2026-12-07) | 39 of 40 work; the only browser report is fullcalendar's `eval` |

Known limits:

- vaadin-fullcalendar 8.0.0 compiles callbacks with `Function()` in its own
  client code. No fallback can fix that; only its maintainer can.
- The maplibre marker sends a script with a new UUID each time, so no
  fallback can match it. The marker is removed in step 9.
- Development mode with the enforced Spring Security policy: the page served
  while the dev server starts or restarts has an inline script without a
  nonce, so the first load after a restart can fail; a reload works.
- Any Content Security Policy in Spring Security, even one with only
  `frame-ancestors`, makes Spring create a nonce. Vaadin then uses that nonce
  and sends no report-only policy of its own in the `warn` mode. This is why
  step 0 restricts framing with `X-Frame-Options`.

## Module calls as JavaScript initializers (vaadin/flow#27771)

Branch `demo/js-initializer-27771`, on top of the last migration step, built
against Flow `main` (`vaadin.version` 25.5-SNAPSHOT). It needs a local Flow
build of vaadin/flow#27793 (`Element.addJsInitializer(Class,
SerializableBiConsumer)`), branch `feat/module-js-initializer`, which also has
#27792 (needed for cases 5, 6 and 13). vaadin/flow#27769 is not needed; it
comes later, on top of this branch.

Build: in Flow, on `feat/module-js-initializer`,
`mvn install -DskipTests -pl flow-client,flow-server,flow-build-tools,flow-plugins/flow-maven-plugin -am`.
Then here: `mvn install -DskipTests -Dvaadin.force.production.build=true` once
online (it downloads the 25.5 platform nightly), and with `-o` after that, so
that Maven does not take a newer nightly Flow instead of the local one. After
a run in development mode, delete `app/src/main/frontend/generated` before a
production build: development mode writes the Copilot import into
`vaadin.ts`, and the production bundle then fails at startup.

- The connectors of `Sparkline` (`addJsInitializer(SparklineConnector.class,
  SparklineConnector::init)`) and of the in-house `Gauge` are installed by
  a module call as the initializer of the element, so they run again for
  each new DOM element and clean up when it is discarded. The values go
  through calls on the element (`SparklineJs`, `GaugeJs`), which wait while
  the element is hidden. `Gauge` replaces its initializer when the label
  formatter changes, since a changed argument is sent only on the next run.
- The `/initializers` view (package `org.vaadin.example.initializers`)
  checks the cases below. A connector module writes each step to
  `window.__initLog`, and `recording/initializers.mjs` compares the entries.

Tested 2026-12-08, production mode, strict policy. Builds A-C are on the 25.4
branch (f4f38f95aa), with the PR diffs applied; build D is the PR branch on
`main`:

- A: #27793 alone (5dfc882cd4, before it was stacked), no #27792
- B: earlier heads, #27792 41d9fa49a8 + #27793 5dfc882cd4
- C: #27792 e0d4a02d21 + #27793 e9856a2a56, on 25.4
- D: `feat/module-js-initializer` 58698302c9 on `main` (#27792 63fec3de44
  merged in): cases 1-15 and the dashboard give the same result as C

| Case | A | B | C |
|---|---|---|---|
| 1. Runs on attach, `this` is the module | ok | ok | ok |
| 2. Hidden from the start, with an element call | nothing sent; when shown: initializer, then the call | same | same |
| 3. Detach, attach in a later round trip | cleanup, then a new run | same | same |
| 4. Move in one round trip | no cleanup, no new run | same | same |
| 5. Element call, detach in the same round trip, attach later | **the call runs first, without the connector** | new run first, then the call | same as B |
| 6. Element call made before `addJsInitializer` | the call runs first, without the connector | initializer first, then the call | same as B |
| 7. Registration removed | cleanup, no new run after detach and attach | same | same |
| 8. No call, two calls, a call after the initializer, `then()` | refused, with clear messages | same | same |
| 9. Cleanup from a promise, element removed before it arrives | cleanup called when it arrives | same | same |
| 10. Result that is not a cleanup | error in the browser console (production mode needs `localStorage['vaadin.browserLog'] = 'true'`); it names the call by its hash | same | same |
| 11. Page call (`executeModuleJs`) after the initializer, same round trip | the page call runs first, without the connector | same | same |
| 12. Module that no view shown so far loaded | loaded and run, but an element call made after the initializer runs first, without the connector | same | same |
| 13. Element call, then the initializer replaced, one round trip | call, old cleanup, new run | **new run, call, then the old cleanup** | old cleanup, new run, then the call |
| 14. Element call, then the registration removed, one round trip | the call, then the cleanup | same | same |
| 15. Gauge: new label formatter on an attached gauge | works | **label gone, errors in the browser**: the old cleanup removes the connector of the new run | works |
| Dashboard sparkline and gauge | work | work | work |

The 40-feature smoke check gives 39 of 40 with C, as before (only
vaadin-fullcalendar fails). Its combo box check can fail now and then (5 in
40 runs with C): it presses ArrowDown before the filtered item is ready.
With a wait for the item it passed 24 of 24, and no code of #27792 runs on
that view.

Cases 16-21 look for gaps that the PRs do not promise to cover. The script
prints `GAP` for 16, 17 and 20 (other element hidden), not a failure; the others are normal checks.

| Case | C | D |
|---|---|---|
| 16. `async` module function that installs the connector after an `await`, element call in the same round trip | **the call runs first, without the connector**: the client does not wait for the promise before the next calls | same |
| 17. Initializer replaced while the promise of the old one is pending | new run and the call work, but when the old call resolves, it installs its connector, and its cleanup runs at once and **removes the connector of the new run**; later calls find no connector | fixed by bf9727214c: the new run waits for the old cleanup, and the new connector stays. **The call made with the replace runs before the new run, without a connector** (the Javadoc now says this) |
| 18. Mutable argument (`List`) changed after `addJsInitializer`, then detach and attach | nothing is sent on the change, the re-run sends the current content (`public\|SECRET-ADDED`); the Javadoc said the arguments are fixed | same; the Javadoc now describes this (d37c1cd20b), so the script checks it as a normal case |
| 19. Parent hidden from the start, element visible | nothing sent; when shown: initializer, then the call | same |
| 20. Another element as an argument of the initializer: visible (control), hidden from the start, not attached | - | visible: initializer, then the call. **Hidden: the initializer waits until the other element is shown, but the element call runs at once, without the connector**; nothing of the hidden element is sent. Not attached: the initializer gets `null` (as `Page` documents for element arguments) and does not run again when the element is attached |
| 21. Module function that throws | - | the generated wrapper is `async`, so the throw is a rejection: "Exception is thrown while running the addJsInitializer call ..." is logged, the element call still runs, detach and attach runs it again, removing the registration logs nothing |

## Run

```
mvn install -DskipTests
cd app
mvn spring-boot:run                          # development mode
mvn package && java -jar target/app-1.0-SNAPSHOT.jar   # production mode
```

To run an older step, check it out in its own worktree:
`git worktree add --detach ../step-08 demo/step-08-chart-function`. Step 8
with the strict mode shows how the add-ons fail without fallbacks:
`java -jar target/app-1.0-SNAPSHOT.jar --vaadin.contentSecurityPolicy=strict`.

Hotswap without a restart (video 8) uses the dev loop:

```
cd app
mvn vaadin:install-dev-cli
VAADIN_DEV_DAEMON_OPTS="-Dvaadin.frontend.hotdeploy=true" .vaadin/vaadin-dev start
# change the @JsExpression of a JsInvokers method, then:
.vaadin/vaadin-dev apply --no-restart && .vaadin/vaadin-dev apply
```

## Videos

Silent videos with captions, recorded with Playwright from the states above
(1600×900, H.264). Each one stands alone, so you can pick by time. The box at
the top right of the pages copies the CSP messages of the browser console.
The videos are not in the repository; the scripts that record them are in
`recording/`.

| # | Video | Length | Shows |
|---|---|---|---|
| 1 | Your Vaadin components already work | 2:31 | The policy header, a check that the browser blocks a string, `/components` used under `strict` with no violations |
| 2 | Find what needs to change: the warn mode | 2:57 | The property, a warning with its declaration, the report-only header and the browser reports, the summary of 34 calls |
| 3a | Fix your own code: executeJs | 2:15 | The view failing before, steps 2-4 (also a typed `JavaScriptResult<String>`) and the result |
| 3b | Fix your own code: templates, snippets, filters and charts | 2:35 | The view failing before, steps 5-8 and the result |
| 4 | Add-ons that you can not change | 1:56 | A view that fails under `strict`, `@JsStringFallback`, vaadin-fullcalendar still failing, the limits |
| 5 | Make your own add-on compatible | 2:55 | The dashboard failing before, step 10 and the result |
| 6 | Spring Security | 2:29 | The old configuration without a policy, steps 11 and 13 (`reportOnly()` together with the `warn` mode), the nonce, login under the policy |
| 7 | External resources and going live | 1:56 | The report-only reports, step 12, the final production check |
| 8 | Developer experience | 2:20 | A string call refused in development mode, the fix, hotswap of a `@JsExpression` without a restart |

## Recording the videos

`recording/` has the scripts (Node.js, Playwright and ffmpeg-static). They
are not part of the application. A Chrome screencast of one page is encoded
by ffmpeg; captions, slides, the pointer and the console box are drawn into
the page. The slides show the diffs between the step tags, so the scripts
need this Git checkout.

| File | What it does |
|---|---|
| `videos.mjs` | The videos: `node videos.mjs v1 v3a ...` or `node videos.mjs all`, into `recording/videos/` |
| `lib.mjs` | Recorder, captions, slides, console box |
| `smoke.mjs` | Uses the 40 features once: `node smoke.mjs http://localhost:8092` |
| `run-app.sh` | Starts the application of this checkout: `./run-app.sh dev 8091` or `./run-app.sh prod 8092` |
| `build-step.sh` | Builds an older step in its own worktree: `./build-step.sh step-08` |
| `sheet.sh`, `grid.sh` | Frames of a video, to check it without watching it |

The videos read the applications from these ports:

| Port | Step | Mode |
|---|---|---|
| 8091 | 13 (this checkout) | dev loop, `vaadin.frontend.hotdeploy=true` (see Run) |
| 8092 | 13 (this checkout) | production |
| 8093 | 1 | development, `warn` |
| 8094 | 8 | production, `--vaadin.contentSecurityPolicy=strict` |
| 8095 | 11 | production |
| 8096 | 1 | production, `--vaadin.contentSecurityPolicy=strict` |
| 8097 | 4 | production, `--vaadin.contentSecurityPolicy=strict` |

For a production step: `./build-step.sh step-08`, then
`APP=<worktree>/app ./run-app.sh prod 8094 --vaadin.contentSecurityPolicy=strict`.
For step 1 in development mode: `./build-step.sh step-01 install`, then
`APP=<worktree>/app ./run-app.sh dev 8093`.

The warn-mode video reads the warnings from `recording/logs/warn-step01.log`:
run `node smoke.mjs http://localhost:8093` and copy
`recording/logs/app-dev-8093.log` to that file.

```
cd recording
npm install
npx playwright install chromium
node videos.mjs all
```

The dev-loop video changes and restores files in `app/`; run it with no
other changes in the checkout.
