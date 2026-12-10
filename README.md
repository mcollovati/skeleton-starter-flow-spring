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

Vaadin 25.5-SNAPSHOT (the main branch, tested 2026-12-09). It has all the
CSP changes of 25.4. 25.4-SNAPSHOT still misses a Grid fix
(vaadin/flow-components#10963): without it, `/components` shows errors in the
browser console. Charts needs a Vaadin license for the production build.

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
| `demo/step-11-spring-security-report-only` | Vaadin's strict policy in Spring Security (`contentSecurityPolicy()`). The `warn` mode makes it report-only |
| `demo/step-12-external-resources` | The sources that the reports showed (fonts, image, IFrame, maplibre) |
| `demo/step-13-strict` | `strict` mode: Spring Security enforces the policy in a production build |

## Results (25.5-SNAPSHOT, 2026-12-09)

A Playwright check uses 40 features once and collects the browser's
`securitypolicyviolation` events.

| State | Result |
|---|---|
| Step 0, development mode (25.4-SNAPSHOT, 2026-12-04) | 40 of 40 work |
| Step 1, development mode, `warn` | 40 of 40 work; 34 calls logged, none from `/components`; the browser reports the string calls (as `eval`), the inline `onclick`, fonts, image, IFrame, maplibre and fullcalendar's `eval`, and nothing from Vaadin's own code |
| Step 11, production, `warn` + report-only policy | 40 of 40 work; the browser reports fonts, image, IFrame, maplibre and fullcalendar's `eval` |
| Step 13, production, `strict` + enforced policy | **39 of 40 work**; only vaadin-fullcalendar fails |
| Step 13, dev loop with Vite, `strict` + report-only policy | 40 of 40 work; the only browser report is fullcalendar's `eval`. In development mode the policy is always report-only |

Known limits:

- vaadin-fullcalendar 8.0.0 compiles callbacks with `Function()` in its own
  client code. No fallback can fix that; only its maintainer can.
- The maplibre marker sends a script with a new UUID each time, so no
  fallback can match it. The marker is removed in step 9.
- Any Content Security Policy in Spring Security, even one with only
  `frame-ancestors`, makes Spring create a nonce. Vaadin then uses that nonce
  and sends no report-only policy of its own in the `warn` mode. This is why
  step 0 restricts framing with `X-Frame-Options`.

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
| 5 | Make your own add-on compatible | 3:01 | The dashboard failing before, step 10, the result, and why to test add-ons in a production build |
| 6 | Spring Security | 2:27 | The old configuration without a policy, steps 11 and 13 (the `warn` mode makes the policy report-only), the nonce, login under the policy |
| 7 | External resources and going live | 2:01 | The report-only reports, step 12, the final production check |
| 8 | Developer experience | 2:18 | A string call refused in development mode, the fix, hotswap of a `@JsExpression` without a restart |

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
