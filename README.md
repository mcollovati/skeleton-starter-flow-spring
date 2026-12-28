# CSP reproducers, all in one application

This branch (`repro/csp-all`) collects the use cases of the CSP reproducer
branches into one place. The original branches are not changed. Use them
when you need the exact state that was tested for a PR.

Vaadin **25.4.0-rc5**, Spring Boot 4.2.0. The root application runs with
`vaadin.contentSecurityPolicy=strict`. Open http://localhost:8080/ for an
index of all cases.

The root is one Spring Boot application. Five folders are separate Maven
projects, because they need their own build setup (an add-on module, Maven
profiles, a Spring Security setup or an application filter). They are not
part of the root build.

## Where each case comes from

| Package / folder | Source branch | Flow PR or issue | Notes |
|---|---|---|---|
| `snippets` | `repro/js-snippets` | #26830 | `docs/CSP-NOTES.md`, `docs/DYNAMIC-IMPORT-NOTES.md` |
| `triggers` | `repro/trigger-snippets-26889` | #26889 | `docs/TRIGGER-SNIPPETS-NOTES.md` |
| `initializers` | `demo/js-initializer-27771`, adapted | #27792 | `docs/INITIALIZER-ORDER-NOTES.md` |
| `errors` | `repro/declared-js-errors-27025` | #27025 | `docs/DECLARED-JS-ERRORS-NOTES.md` |
| `executejs` | `repro/declare-simple-executejs-calls` | #26699 | `docs/PR-26699-NOTES.md` |
| `eventdata` | `repro/event-data-snippets` | #25658 | `docs/EVENT-DATA-NOTES.md` |
| `eventdatapath` | `repro/add-event-data-path` | #26999, #27001 | `docs/EVENT-DATA-PATH-NOTES.md` |
| `bundledeventdata` | `repro/bundled-event-data` | #27000 | `docs/BUNDLED-EVENT-DATA-NOTES.md` |
| `domfilters` | `repro/bundled-dom-event-filters-27023` (F1–F19) | #27023 | `docs/DOM-EVENT-FILTER-NOTES.md` |
| `shortcuts` | `repro/declare-shortcut-javascript` | #26953 | `docs/SHORTCUT-NOTES.md` |
| `components` | `repro/grid-strict-csp`, `repro/charts-strict-csp` | | `docs/GRID-CSP-NOTES.md`, `docs/CHARTS-CSP-NOTES.md` |
| `browserless` | `repro/csp-browserless` | | `docs/CSP-BROWSERLESS.md` |
| `pagecalls` | `demo/page-calls-27769` | #27810, flow-components#10960 | `docs/PAGE-CALLS-NOTES.md` |
| `gridvisibility` | new on this branch | #27810, flow-components#10960, #10891 | `docs/PAGE-CALLS-NOTES.md` |
| `addon-fallback/` | `repro/addon-csp-fallback-ecosystem-reachability` (`repro/addon-csp-fallback-ecosystem` + case 15 of `repro/addon-csp-fallback-layer1`) | #26153, #27128, #27077, #27078 | `addon-fallback/README.md` |
| `js-definition-reachability/` | `repro/js-definition-reachability-fallbacks` | #27077, #27078, #27441, #27423, #27424, #27425, #27493, #27568, #27821, #27853, #27884 | `js-definition-reachability/README.md` |
| `spring-security-nonce/` | `repro/csp-spring-security-nonce` | #27471, #27612, #27765 | `spring-security-nonce/README.md` |
| `manual-overrides/` | `repro/csp-manual-overrides` | docs#6882 | `manual-overrides/README.md` |
| `enforced-header/` | `repro/csp-enforced-header-no-warning` | #27764, #27766 | `enforced-header/README.md` |
| `negative-control/` | new on this branch | | `negative-control/renderer-menu/README.md` |

Packages of the root are under `org.vaadin.example`, in `src/main/java` and
`src/test/java`. Routes are the same as in the source branches.

The notes in `docs/` and the READMEs of the folders are copied from the
source branches. Their results and dates describe the Flow build that was
tested at that time, unless a section says 25.4.0-rc4. Build commands in
them refer to the layout of the source branch.

## Changes compared with the source branches

- `/` is now the index of all cases. The skeleton view moved to `/skeleton`
  (`browserless.SkeletonView`). The index views of the shortcut and
  `executejs` branches are now `/shortcut-cases` and `/executejs-cases`.
- `event-data-snippets` had an older copy of `SnippetView` (from before
  vaadin/flow#26830). Only the `js-snippets` version is here.
- Spring Security comes from `declare-simple-executejs-calls`. Only the
  `executejs` views need a login (`user` / `user`). All other views are
  `@AnonymousAllowed`.
- That branch set `@Push(transport = WEBSOCKET)` on `Application`. Here only
  `LogoutView` turns on push, so that push does not change the other cases.
- `vaadin.contentSecurityPolicy=strict` for all cases. The `js-snippets`,
  `event-data-snippets`, `declare-simple-executejs-calls` and shortcut
  branches used `warn`. Use `-Dvaadin.contentSecurityPolicy=warn` to get
  the warnings instead.
- The Node check scripts of `declare-simple-executejs-calls` (`check/`) are
  not included.
- `@AnonymousAllowed` is written fully qualified on the `@Route` line, so
  that line numbers in the views stay the same as in the source branches
  (tests and notes refer to them).
- `/sample.txt` is public in `SecurityConfig`, for the trigger cases.
- The shortcut review tests run with `vaadin.contentSecurityPolicy=warn`,
  the default of their source branch.
- Updated to the merged Flow API: `@JsCalledWith` is now
  `@JsFunctionParameterNames` (vaadin/flow#27018), `OpenInNewTab.onClick`
  is now `Download.onClick(..., DownloadTarget.NEW_TAB)` (vaadin/flow#27074),
  and every `@JsDefinition` extends `JsInvokers` or `JsSnippets`
  (vaadin/flow#27152).
- Renamed for 25.4.0-rc4 (vaadin/flow#27176), in all folders:
  `vaadin.csp` is now `vaadin.contentSecurityPolicy`, `CspViolationException`
  is now `ContentSecurityPolicyViolationException`, and the violation
  reporter logger is
  `com.vaadin.flow.internal.ContentSecurityPolicyViolationReporter`.
- The folders use the released 25.4.0-rc4 (no snapshot BOMs) and Spring
  Boot 4.2.0. Copied without `.github`, `.idea`, `.mvn`, `mvnw`, `LICENSE`
  and the generated bundles.
- `pagecalls`: `PageCallsView` is at `/page-calls` without the main layout.
- `manual-overrides/check/check.mjs` and `enforced-header/check/check.sh` are
  new: they run the cases that the source branches describe as manual steps.
- Not included: `csp-demo` (no own commits), `repro/event-data-bean-decoding`
  (25.3, not CSP), `repro/native-snippet-type-proxy` (Quarkus native) and
  `repro/js-definition-optimize-bundle` (a build-time bundle issue).

## JS calls for hidden elements (vaadin/flow#27810)

25.4 changed how JavaScript calls are ordered, and Flow now holds a page
call with an element argument while that element is hidden.
`docs/PAGE-CALLS-NOTES.md` has the cases, the results and the negative
controls:

| Route | IT | Tests | What |
|---|---|---|---|
| `/page-calls` | `PageCallsIT` | 21 | page calls with element arguments, `@OptionalElement`, order, errors |
| `/grid-visibility` | `GridVisibilityIT` | 16 | Grid, TreeGrid and Grid Pro that are hidden and shown, call order |
| `/connector-visibility` | `ConnectorVisibilityIT` | 12 | ComboBox, MultiSelectComboBox, DatePicker, TimePicker, Tabs, VirtualList |
| `/message-list-visibility` | `MessageListVisibilityIT` | 7 | MessageList items and text are not sent while the list is hidden |
| `/renderer-menu-visibility` | `RendererMenuVisibilityIT` | 10 | LitRenderer captures and data, ContextMenu targets |

## Running

```
./mvnw spring-boot:run                    # development mode
./mvnw test                               # browserless and review tests
# all Playwright ITs, production mode; -Dtest=NONE skips the unit tests,
# because one of them fails on purpose (see below)
./mvnw -Pit clean verify -Dvaadin.force.production.build=true \
    -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false
./mvnw -Pit verify -Dit.test=GridCspIT    # one IT
```

The ITs use Playwright with Google Chrome and open `http://localhost:8080`
(change it with `-Dit.baseUrl`).

Each folder has its own README with its commands. `scripts/run-all.sh` runs
the root and every folder, with every Maven profile and Spring profile
that the READMEs describe, and writes a summary.

## Results on 2026-12-11 (25.4.0-rc5)

All folders now use 25.4.0-rc5. Run with `scripts/run-all.sh` (37 minutes).
The results are the same as on rc4 (next section), with one new expected
failure in the root Playwright ITs.

| Part | Result |
|---|---|
| Root, unit and browserless tests | 13 of 14 pass (vaadin/flow#27171) |
| Root, Playwright ITs (production, strict) | 167 of 168 pass; all 66 hidden-element and call-order tests pass |
| `addon-fallback/` | 34 of 37 pass |
| `js-definition-reachability/`, 9 profile sets in production | 112 tests each; only the expected failures of rc4 |
| `js-definition-reachability/`, development mode | `ModuleCallsIT` 25 of 25 (4 skipped); `SnippetImportIT` only the expected failures |
| `js-definition-reachability/scripts/27568-cases.sh` | 17 of 17 |
| `spring-security-nonce/`, production, 19 cases × `CspCaseIT` | 209 of 209 |
| `spring-security-nonce/`, development, 14 cases × `CspDevModeIT` | 42 of 42 (14 skipped, production only) |
| `manual-overrides/check/check.mjs` | overrides 9 of 9, baseline 7 of 7 |
| `enforced-header/check/check.sh` | 6 of 6 |

New expected failure on rc5:

- `ChartsDeclaredFunctionIT.declaredFunctionInConfiguration_dataLabelsFormatted`
  (root): the view puts an encoded snippet into the chart configuration JSON
  by hand, with the internal `JacksonCodec`. rc5 no longer accepts this, so
  the data labels are not formatted. This is not a supported API; the test
  will move to the real Charts API.

The other expected failures are the same as on rc4 (listed below);
vaadin/flow#27853 is not in rc5 either.

## Results on 2026-12-11 (25.4.0-rc4)

Run again with `scripts/run-all.sh` on 2026-12-11, after the README fixes and
the change from `$()` to `find()` in the browserless tests. The results are
the same as on 2026-12-10, except that M14 now passes in production too.

A detailed summary, with every case and the negative controls, is in
[`docs/RC4-TEST-SUMMARY.md`](docs/RC4-TEST-SUMMARY.md).

| Part | Result |
|---|---|
| Root, unit and browserless tests | 13 of 14 pass |
| Root, Playwright ITs (production, strict) | 168 of 168 pass |
| `addon-fallback/` | 34 of 37 pass |
| `js-definition-reachability/`, 9 profile sets in production | 112 tests each (with M14 updated and M15); only the expected failures below |
| `js-definition-reachability/`, development mode | `ModuleCallsIT` 25 of 25 (4 skipped, with M14 updated and M15); `SnippetImportIT` only the expected failures |
| `js-definition-reachability/scripts/27568-cases.sh` | 17 of 17 |
| `spring-security-nonce/`, production, 19 cases × `CspCaseIT` | 209 of 209 |
| `spring-security-nonce/`, development, 14 cases × `CspDevModeIT` | 42 of 42 (14 skipped, production only) |
| `manual-overrides/check/check.mjs` | overrides 9 of 9, baseline 7 of 7 |
| `enforced-header/check/check.sh` | 6 of 6 |

Expected failures:

- `DelegateOptionsTest` (root): reproduces the open bug vaadin/flow#27171
  (see `docs/SHORTCUT-NOTES.md`).
- `EcosystemCspIT` `enhancedTabs`, `fullCalendar`, `superfields`
  (`addon-fallback/`): these third-party add-ons still need string
  fallbacks that are not declared.
- `SnippetImportIT` (all of it) and `ImportIT.x1_snippetsAccepted`
  (`js-definition-reachability/`): `@JsDefinitionImport` on `JsSnippets`
  needs vaadin/flow#27853, which is not in rc4. `SnippetImportView` fails
  in its static initializer.
- `ImportIT.missingImportingDefinition` (`uses-fix` profiles): vaadin/flow#27078
  is in rc4 (it came to 25.4 with the #27077 pick). The test fails because
  `@Uses(ReflectedImportJs.class)` is on `UsesFixView`, and since
  vaadin/flow#27821 the imported module loads only with the chunk of
  `/uses-fix`. On `/missing-import` the call does nothing and the server logs
  nothing. The browser throws `Frontend/generated/jar-resources/acme-reflected-import.js
  is not loaded, since no view shown so far loaded it. A module is loaded with
  the views that reach the @JsDefinition that imports it, as a @JsModule is.`
- `ImportIT.bundleCarriesOnlyReachedImports`,
  `ImportIT.modulesLoadOnFirstCallAndOnce` and
  `ModuleCallsIT.f1_moduleOfAnotherView_loadedByTheCallOnceWithAWarning`
  (module-invokers profiles): they expect the behaviour of vaadin/flow#27493,
  which vaadin/flow#27821 changed on purpose (modules load with the view
  chunks). See the 2026-12-09 section of
  `js-definition-reachability/README.md`.

Order of element and module calls (`js-definition-reachability/`):

- `ModuleCallsIT` M14: an element call, then `initLazy` through
  `Page.executeModuleJs` with a plain element argument, then another element
  call. On rc4 the calls run in the order they were made
  (`before:missing init after:ready`), as the Javadoc of `JsModuleInvokers`
  says. Before, the module call ran first. The test now expects the rc4
  order.
- M15 (new) is the same with `initLazy(@OptionalElement Element)`: the call
  is not held for the element and runs before the element calls
  (`init before:ready after:ready`). Production and development mode give
  the same orders. So a connector setup call needs `@OptionalElement` to run
  before the element calls of the same round trip, as flow-components#10960
  does.

Other results:

- `MisplacedOptionalJs` in `pagecalls` is wrong on purpose: the production
  build logs an `ERROR` for it (`@OptionalElement` on a `String` parameter;
  it only applies to element parameters).
- ComboBox and MultiSelectComboBox hidden from the start
  (`ConnectorVisibilityIT` C1, M1): an element call that the application
  makes in the constructor runs before the ComboBox connector exists
  (`e1:undefined`). It is the same on 25.4.0-rc3, so it is not a change of
  #27810. The tests check it, so that a change of this order is seen.
- Negative controls (see `docs/PAGE-CALLS-NOTES.md`): with
  flow-components 25.4.0-rc3 (without #10960) on Flow rc4, all of
  `GridVisibilityIT` and `ConnectorVisibilityIT` fail, and `PageCallsIT`
  O and P fail. With `negative-control/renderer-menu` (LitRenderer and
  ContextMenu through page calls), LR1, LR2, LR4 and LR5 fail with "sent
  while hidden".

Not checked here: the login and logout cases of `executejs` (no automated
test).
