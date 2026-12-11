# Test summary: Vaadin 25.4.0-rc4 (2026-12-10)

All CSP reproducer cases, plus new cases for the JS call order changes of
vaadin/flow#27810, run on Vaadin 25.4.0-rc4 (Spring Boot 4.2.0, Google
Chrome, production mode unless said otherwise).

**Result: no regressions found.** Every failure is a known open bug, needs
a PR that is not in rc4, expects a behaviour that was changed on purpose,
or is in a third-party add-on.

**Rerun on 25.4.0-rc5 (2026-12-11):** the same results, with one new
expected failure: `ChartsDeclaredFunctionIT`, which puts an encoded snippet
into the chart configuration JSON by hand with the internal `JacksonCodec`.
rc5 no longer accepts this. See the rc5 section of the
[README](../README.md#results-on-2026-12-11-2540-rc5).

Contents:

1. [Overview](#1-overview)
2. [JS calls for hidden elements](#2-js-calls-for-hidden-elements-vaadinflow27810)
3. [Order of element calls and module calls](#3-order-of-element-calls-and-module-calls)
4. [Negative controls](#4-negative-controls)
5. [Other CSP areas](#5-other-csp-areas)
6. [Expected failures](#6-expected-failures)
7. [Notes and open points](#7-notes-and-open-points)
8. [How to run](#8-how-to-run)

## 1. Overview

| Part | Tests | Result |
|---|---|---|
| Root application, Playwright ITs (strict) | 168 | 168 pass |
| Root application, unit and browserless tests | 14 | 13 pass, 1 known bug ([vaadin/flow#27171](https://github.com/vaadin/flow/issues/27171)) |
| Hidden elements and call order (part of the 168) | 66 | 66 pass |
| `addon-fallback/` (ACME add-on + real ecosystem add-ons) | 37 | 34 pass, 3 third-party add-ons |
| `js-definition-reachability/`, 9 production profile sets | 111 each | expected failures only (see 6) |
| `js-definition-reachability/`, `ModuleCallsIT` with M14/M15 | 29 | production 28 pass (F1 expected); development 25 pass, 4 skipped |
| `js-definition-reachability/scripts/27568-cases.sh` | 17 | 17 pass |
| `spring-security-nonce/`, 19 production cases × `CspCaseIT` | 209 | 209 pass |
| `spring-security-nonce/`, 14 development cases × `CspDevModeIT` | 56 | 42 pass, 14 skipped (production only) |
| `manual-overrides/check/check.mjs` | 9 + 7 | all as expected |
| `enforced-header/check/check.sh` | 6 | 6 pass |

## 2. JS calls for hidden elements (vaadin/flow#27810)

In 25.4.0-rc4, Flow holds a page call (`Page.executeJs(Class)`,
`Page.executeModuleJs(Class)`) while an element argument is hidden or not
attached, as it already held element calls. `@OptionalElement` marks an
argument that does not hold the call. flow-components#10960 marks the
connector setup calls with it.

**Expected in every test, in addition to the column "Expected":** no browser
error and no CSP violation (the application runs with
`vaadin.contentSecurityPolicy=strict`). "Sent" and "not sent" mean that the
marker of the case is or is not found in the initial page and the server
responses (UIDL). More details: [`PAGE-CALLS-NOTES.md`](PAGE-CALLS-NOTES.md).

### 2.1 Page calls (`/page-calls`, `PageCallsIT`, 21 tests)

Cases from `demo/page-calls-27769`. `Sparkline` and `Gauge` are small
components whose connector is set up and updated with page calls that take
the element as argument. The markers are numbers or `SECRET-*` strings.

| Case | What | Expected |
|---|---|---|
| A | Sparkline hidden from the start | marker not sent while hidden; sent when shown; 3 points drawn |
| B | hide, then update | not sent while hidden; sent when shown; 4 points |
| C | update, then hide in the same request | not sent while hidden; sent when shown; 5 points |
| D | Gauge hidden from the start (init and `setValue` page calls) | not sent while hidden; when shown, init runs before `setValue`: label `7171 %` |
| E | hide, then a page call and an element call | nothing runs while hidden; when shown, the page call runs first (`seen=6`) |
| F | update, then move to another parent | sent at once; 4 points; element is in the new parent |
| G | update, then remove; add back | not sent while detached; on re-attach the kept update and the init are both sent, the update first, so the plain Sparkline connector throws one `setAttribute` error (documented behaviour of #27810) |
| G2 | hide and update, remove later, add back | the held update is dropped; only the init is sent; 3 points |
| S | as G, with the connector pattern that the `Page` Javadoc recommends | works after re-attach: 5 points, no error |
| H | page call for an element that is not attached yet | held until attached (later or in the same request); never attached: dropped, no call with `null` |
| I | `@OptionalElement` parameter and method | an optional element does not hold the call (sent at once, `null` if it is not attached); a hidden owner still holds it until shown |
| J | a component (not an element) as parameter | held while hidden, sent when shown |
| O | Grid, TreeGrid, VirtualList, Tabs, ComboBox in a hidden container | no item sent while hidden; all render correctly when shown |
| Q | string call matched by a declared fallback | not held (sent as before, by design) |
| R | element call with `@OptionalElement` | refused on the method; on a parameter, held while the owner is hidden, runs when shown |
| K | page call whose element arguments belong to two owners | refused for a page call, accepted for an element call |
| L | misplaced `@OptionalElement` (`MisplacedOptionalJs`) | refused at run time; the build logs an `ERROR` |
| M | owner that is disabled | info only; the optional variant answers `enabled: pong` |
| N | media `play()` on a player that is disabled or hidden | visible players do not wait; the never-shown player is info only |
| P (2 tests) | Grid Pro with a text editor and with a custom editor | created, a cell can be edited, the server gets the new value |

**21 of 21 pass.**

### 2.2 Grid, TreeGrid, Grid Pro (`/grid-visibility`, `GridVisibilityIT`, 16 tests)

Each case changes a Grid while it is hidden, then shows it. Probe calls
write `<step>:<typeof $connector>` into an attribute (`e` = element call,
`p` = page call), so the test sees the order of the calls and whether the
Grid connector existed when each ran (`object` = yes).

| Case | What | Expected |
|---|---|---|
| V1 | hidden from the start, element call in the constructor | the call does not run while hidden; when shown it runs after the connector exists: `e1:object` |
| V2 | hide, change items, show (three requests) | the new items are shown, the old ones are not |
| V3 | hide, change items, show (one request) | new items shown, old ones not |
| V4 | change items, then hide (one request); show | hidden; when shown, new items, old ones not |
| V5 | 9 quick clicks without waiting, each toggles visibility and sets new items; then one more | after 9: `gen=9`, hidden; after 10: visible, only the items of generation 10 |
| V6 | hide, select row 500, `scrollToIndex(499)`, show | row 500 is selected and shown, row 1 is scrolled away |
| V7 | hide, open the details of row 2, show | the details of row 2 are shown |
| V8 | TreeGrid: hide, expand the root, show | the root and its two children are shown |
| V9 | Grid on a TabSheet tab that is not selected: change items, select the tab | new items, old ones not; the same after switching tabs again |
| V10 | hide parent and Grid, change items, show parent, show Grid | the Grid stays hidden while only the parent is shown; then new items |
| V11 | hide, remove, change items, add back hidden, show | new items, old ones not |
| V12 | hide, hide a column, add a column, show | the new column is shown with its values, the hidden column is not |
| V13 | hide, edit an item + `refreshItem`, add an item + `refreshAll`, show | the edited and the added item are shown, the old text is not |
| V14 | while hidden: page call p1, element call e1, `scrollToIndex`, page call p2, `setItems`, element call e2; show; then e3 and p3 while visible | nothing runs while hidden; when shown `p1:object,e1:object,p2:object,e2:object` (order of the calls, all with the connector) and the new items; then `…,e3:object,p3:object` |
| V15 | Grid in a Dialog: close, change items, open | new items, old ones not |
| V16 | Grid Pro created hidden, shown, edited, hidden, shown, edited | both edits reach the server (`edited=v16-first`, `edited=v16-second`) and are shown |

**16 of 16 pass.**

### 2.3 Other connectors (`/connector-visibility`, `ConnectorVisibilityIT`, 12 tests)

All the other flow-components connectors that make page calls with an
element argument in rc4 (searched in the sources of the 25.4.0-rc4 tag).
Map makes page calls too, but without an element argument. The probe is the
same as in 2.2.

| Case | Component | What | Expected |
|---|---|---|---|
| C1 | ComboBox | hidden from the start, element call in the constructor; shown, opened | the call does not run while hidden; when shown it runs before the connector exists, `e1:undefined` (the same on rc3, see 7); the items open |
| C2 | ComboBox | hide, new items and value, probe call; show | value `c2-new-2`; the probe runs with the connector (`e2:object`); new items, old ones not |
| C3 | ComboBox (lazy, server-side filter) | hidden from the start; show, type `item-150` | the filtered item is shown, the others are not |
| M1 | MultiSelectComboBox | hidden from the start, two values selected while hidden; show | `e1:undefined` as C1; the selected items are `m1-item-1`, `m1-item-3`; the items open |
| D1 | DatePicker | hidden from the start, locale de-DE | the call does not run while hidden; when shown, value formatted by the connector `24.12.2026`, `e1:object` |
| D2 | DatePicker | hide, locale en-US and a new value, show | `2.1.2026` before; `12/24/2026` after |
| T1 | TimePicker | hidden from the start, en-US | `2:30 PM`, `e1:object` |
| T2 | TimePicker | hide, locale de-DE and a new value, show | `9:15 AM` before; `14:30` after |
| B1 | Tabs | hidden from the start; show, select, add a tab, select it | each selection reaches the server (`selected=b1-tab-2`, then `b1-tab-3`) |
| B2 | Tabs | hide, add a tab, select it, remove the first; show, select another | tab 3 is selected, tab 1 is gone; selecting tab 2 reaches the server |
| L1 | VirtualList | hidden from the start | the call does not run while hidden; items shown, `e1:object` |
| L2 | VirtualList | hide, new items, `scrollToIndex(250)`, probe call; show | item `l2-new-251` is shown, the old items are not; `e2:object` |

**12 of 12 pass.**

### 2.4 Components whose calls carry data (17 tests)

flow-components#10891 explains why MessageList, LitRenderer and the
ContextMenu target keep element calls: page calls are sent even while the
component is hidden, so they must never carry items, text or templates.
These tests look for `SECRET-*` markers in the initial page and in every
server response.

`/message-list-visibility`, `MessageListVisibilityIT` (7 tests):

| Case | What | Expected |
|---|---|---|
| ML1 | hidden from the start with an item | not sent while hidden; sent when shown, and the item is shown |
| ML2 | hide, `setItems` | not sent while hidden; when shown, only the new item |
| ML3 | hide, `appendText` twice (streaming), `addItem`; show | not sent while hidden; when shown, the full text `ml3 start SECRET-ML3a SECRET-ML3a`, then the added item, in this order |
| ML4 | hidden parent, `setItems` | not sent while the parent is hidden; new item shown when the parent is shown |
| ML5 | hide, `setItems`, remove; add back and show | not sent while hidden or detached; when shown, only the new item |
| ML6 | hide, `setMarkdown(true)`, `setItems` with `**bold**`; show | not sent while hidden; rendered as `<strong>` |
| ML7 | hide and show, then `appendText`; hide, show, `appendText` again | the appended text is shown each time |

`/renderer-menu-visibility`, `RendererMenuVisibilityIT` (10 tests):

| Case | What | Expected |
|---|---|---|
| LR1 | Grid column with a declared LitRenderer (capture + item property), hidden from the start | capture and item not sent while hidden; when shown, the cell shows `SECRET-LR1-cap: SECRET-LR1-item` |
| LR2 | hide, add a LitRenderer column and new items, show | not sent while hidden; the cell shows capture and item |
| LR3 | a template function (`functions.pick`) after hide and show | clicking the button in row 2 calls the server: `picked=lr3-row-2` |
| LR4 | VirtualList with a LitRenderer, hidden from the start | not sent while hidden; capture and item shown |
| LR5 | ComboBox with a LitRenderer, hidden from the start; shown, opened | not sent while hidden; the item shows capture and item |
| CM1 | ContextMenu whose target is hidden from the start; show, right click, pick | menu items not sent while hidden; the menu opens and the item calls the server |
| CM2 | hide the target, `setOpenOnClick(true)`, show, left click | the menu opens on a left click; the item calls the server |
| CM3 | hide and remove the target, add it back, show, right click | the menu opens; the item calls the server |
| CM4 | add a checkable, checked item while the target is hidden; show, open | not sent while hidden; the item is shown checked; clicking it toggles it (`clicked=added false`) |
| CM5 | GridContextMenu on a Grid hidden from the start; right click on row 2 | not sent while hidden; the menu opens and gets the row: `clicked=cm5-row-2` |

**17 of 17 pass.**

## 3. Order of element calls and module calls

`js-definition-reachability/`, `ModuleCallsIT`. In one click, the view makes
an element call on a box, then `initLazy` (which sets up a connector)
through `Page.executeModuleJs`, then another element call.

| Row | `initLazy` argument | Order before rc4 | Order on rc4 |
|---|---|---|---|
| M14 | plain `Element` | `init before:ready after:ready` | `before:missing init after:ready` |
| M15 | `@OptionalElement Element` | – | `init before:ready after:ready` |

- With a plain element argument, the module call now waits with the calls of
  that element, so the calls run in the order they were made. This is what
  the Javadoc of `JsModuleInvokers` says ("in the order of the calls"), and
  it fixes "Finding 2" of `js-definition-reachability/README.md`.
- With `@OptionalElement`, the call is not held for the element and runs
  before the element calls of the same round trip. This is what the
  connector setup calls of flow-components#10960 rely on.
- The same in production and development mode.
- Possible effect on applications: code that makes an element call before
  setting up its own connector, in the same round trip, and relied on the
  setup running first, now sees no connector. The fix is `@OptionalElement`
  on the setup call, or making the calls in the order they must run.

## 4. Negative controls

A negative control checks that the tests fail when the fix is missing.

| Control | Result |
|---|---|
| Flow rc4 + flow-components 25.4.0-rc3 (without #10960) | `GridVisibilityIT` 16 of 16 fail (`Cannot read properties of undefined (reading 'reset')`, `e1:undefined`, Grid Pro cannot be created); `ConnectorVisibilityIT` 12 of 12 fail (`updateI18n` on undefined, unformatted dates, `e1:undefined`); `PageCallsIT` O and both P cases fail |
| Vaadin 25.4.0-rc3 (Flow before #27810) | `GridVisibilityIT` V14 fails: the page calls `p1,p2` run while the Grid is hidden |
| [`negative-control/renderer-menu`](../negative-control/renderer-menu/README.md): LitRenderer and ContextMenu changed to page calls with `@OptionalElement` (the change #10891 warns against) | LR1, LR2, LR4, LR5 fail with "sent while hidden". LR3 (no marker) and CM1–CM5 pass |

Why the ContextMenu cases pass in the last control: the target setup call
carries only the target element and the name of the open event. The menu
and its items are attached to the UI only after the
`vaadin-context-menu-before-open` round trip, so the items never reach the
browser before the menu is opened, whatever kind of call sets up the
target. There is no data for the tests to catch; they check that the menu
works after hide and show.

The MessageList cases were not run with a control: their calls are element
calls, which were held while hidden before #27810 too. The tests guard
against a future change to page calls.

## 5. Other CSP areas

| Area | Folder / package | Flow PRs | Result on rc4 |
|---|---|---|---|
| JS snippets, triggers, declared JS errors, `executeJs` declarations | `snippets`, `triggers`, `errors`, `executejs` | #26830, #26889, #27025, #26699 | pass |
| Event data, event data paths, bundled event data, DOM event filters | `eventdata`, `eventdatapath`, `bundledeventdata`, `domfilters` (F1–F19) | #25658, #26999, #27001, #27000, #27023 | pass |
| Shortcuts | `shortcuts` | #26953 | pass, except [#27171](https://github.com/vaadin/flow/issues/27171) |
| Grid and Charts under strict CSP | `components` | | pass |
| Browserless CSP checks | `browserless` | | pass |
| Add-on string fallbacks and the optimized bundle | `addon-fallback/` | #26153, #27128, #27077, #27078 | ACME cases pass; 3 ecosystem add-ons fail |
| JS definition reachability, module invokers, imports | `js-definition-reachability/` | #27441, #27423, #27424, #27425, #27493, #27568, #27821 | expected failures only |
| Spring Security nonce | `spring-security-nonce/` | #27471, #27612, #27765 | 19 + 14 cases pass |
| Function/eval overrides for add-on frontend code | `manual-overrides/` | docs#6882 | overrides and baseline as expected |
| Warning for an existing enforced CSP header | `enforced-header/` | #27764, #27766 | 6 of 6 |

## 6. Expected failures

| Test | Why |
|---|---|
| `DelegateOptionsTest.browserDefaultAllowedLater_delegateFollows` | open bug [vaadin/flow#27171](https://github.com/vaadin/flow/issues/27171): changing `setBrowserDefaultAllowed` on an active shortcut does not update the keydown delegate |
| `EcosystemCspIT` `enhancedTabs`, `fullCalendar`, `superfields` | these third-party add-ons do not declare their string fallbacks yet |
| `SnippetImportIT` (all), `ImportIT.x1_snippetsAccepted` | `@JsDefinitionImport` on `JsSnippets` needs vaadin/flow#27853 (open) |
| `ImportIT.missingImportingDefinition` (`uses-fix` profiles) | vaadin/flow#27078 is in rc4. `@Uses` is on `UsesFixView`, so since vaadin/flow#27821 the module loads only with the `/uses-fix` chunk; on `/missing-import` the browser throws "acme-reflected-import.js is not loaded, since no view shown so far loaded it", the server logs nothing |
| `ImportIT.bundleCarriesOnlyReachedImports`, `ImportIT.modulesLoadOnFirstCallAndOnce`, `ModuleCallsIT.f1_…` | expect the behaviour of vaadin/flow#27493, which vaadin/flow#27821 changed on purpose (modules load with the view chunks) |
| `ChartsDeclaredFunctionIT` (rc5 only) | puts an encoded snippet into the chart configuration JSON by hand with the internal `JacksonCodec`; rc5 no longer accepts this; the test will move to the real Charts API |

## 7. Notes and open points

- **ComboBox hidden from the start (C1, M1).** An element call that the
  application makes in the constructor runs before the ComboBox connector
  exists (`e1:undefined`), because ComboBox sets up its connector with an
  element call when it is attached. 25.4.0-rc3 does the same, so it is not
  a change of #27810. The tests check the current order, so that a change is
  seen. Grid is different: its setup is a page call with `@OptionalElement`.
- **`MisplacedOptionalJs`** (case L) is wrong on purpose: the production
  build logs an `ERROR` for `@OptionalElement` on a `String` parameter.
- **Check scripts.** The first full run had failures in
  `manual-overrides/check/check.mjs` (Playwright's own `evaluate` went
  through the overridden `eval()`) and `enforced-header/check/check.sh`
  (`mvn clean` deleted its log folder; old property name). These were bugs in
  the scripts, now fixed; both pass.
- **Not covered:** the login and logout cases of `executejs` (no automated
  test), hotswap.

## 8. How to run

```
# everything (needs Maven, Google Chrome, Node, and PW_CORE set to a
# playwright-core folder); prints where the logs and SUMMARY.txt are
PW_CORE=/path/to/playwright-core scripts/run-all.sh

# only the root Playwright ITs, production mode
./mvnw -Pit clean verify -Dvaadin.force.production.build=true \
    -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false

# only the hidden-element ITs
./mvnw -Pit clean verify -Dvaadin.force.production.build=true \
    -Dtest=NONE -Dsurefire.failIfNoSpecifiedTests=false \
    -Dit.test='PageCallsIT,GridVisibilityIT,ConnectorVisibilityIT,MessageListVisibilityIT,RendererMenuVisibilityIT'

# M14 and M15
cd js-definition-reachability
mvn clean install -DskipTests -pl addon -Pmodule-invokers
mvn clean -Pit,module-invokers verify -pl app -Dit.test=ModuleCallsIT
```

The ITs open `http://localhost:8080` (change it with `-Dit.baseUrl`). Each
folder's README has its own commands.
