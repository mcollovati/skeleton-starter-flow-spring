# JS calls for hidden elements (vaadin/flow#27810, flow-components#10960)

vaadin/flow#27810 (picked to 25.4, in 25.4.0-rc4) holds a JS call through
the page (`Page.executeJs(Class)`, `Page.executeModuleJs(Class)`) while its
element or component argument is hidden or not attached, as a call on the
element is held. `@OptionalElement` marks an argument that does not hold the
call. vaadin/flow-components#10960 (25.4 pick #10963, in 25.4.0-rc4) marks
the Grid connector setup and the Grid Pro editor arguments with it.

The main change is the order in which JS calls run. A regression can show up
almost anywhere, but the biggest risk is in complex components like Grid,
and much of the logic is about what happens while a component is hidden.
Two views cover this:

| View | Package | Test | Source |
|---|---|---|---|
| `/page-calls`, cases A–S | `pagecalls` (+ `com.acme.widgets.Gauge`) | `PageCallsIT` | `demo/page-calls-27769` (`PageCallsView`, `recording/page-calls.mjs`) |
| `/grid-visibility`, cases V1–V16 | `gridvisibility` | `GridVisibilityIT` | new |
| `/connector-visibility`, cases C, M, D, T, B, L | `gridvisibility` | `ConnectorVisibilityIT` | new |
| `/message-list-visibility`, cases ML1–ML7 | `gridvisibility` | `MessageListVisibilityIT` | new |
| `/renderer-menu-visibility`, cases LR1–LR5, CM1–CM5 | `gridvisibility` | `RendererMenuVisibilityIT` | new |

Both tests fail on any browser error or CSP violation.

## `/page-calls` (A–S)

Ported from `demo/page-calls-27769`. `PageCallsIT` is a Java port of
`recording/page-calls.mjs`, one test per case, each on a new page. The
markers (4242, SECRET-H1, ...) are looked for in the UIDL responses. See the
README of that branch for the full table. Changes:

- `Sparkline`, `SparklineConnector` and `sparkline.js` are in `pagecalls`;
  `Gauge` and `acme-gauge.js` come from the `acme-widgets` module of the demo.
- G asserts the documented behaviour: a call made before the element is
  detached in the same request is kept and sent on re-attach, ahead of the
  init of `onAttach`, so the plain Sparkline connector fails in the browser
  (one expected `setAttribute` page error). S is the connector pattern that
  the `Page` Javadoc recommends, and passes.
- M (disabled owner) and the never-shown players of N are printed as info.
- `MisplacedOptionalJs` (case L) is wrong on purpose: the build logs one
  `ERROR` for it ("Leaving the JavaScript of this definition out of the
  bundle ...").

## `/grid-visibility` (V1–V16)

Each case changes a Grid while it is hidden, then shows it, and checks what
the browser shows. `GridProbeJs` (element call) and `PageGridProbeJs` (page
call with the Grid as argument, no `@OptionalElement`) append
`<step>:<typeof $connector>` to the `data-order` attribute of the Grid, so
the order of the calls, and whether the Grid connector existed when each
ran, can be read.

| Case | What |
|---|---|
| V1 | hidden from the start, element call made in the constructor: held, runs after the connector exists (`e1:object`) |
| V2 | hide, change items, show: three requests |
| V3 | hide, change items, show: one request |
| V4 | change items, then hide: one request |
| V5 | 9 quick clicks without waiting, each switches visibility and sets new items; then one more |
| V6 | hide, select row 500, scrollToIndex(499), show |
| V7 | hide, open row details, show |
| V8 | TreeGrid: hide, expand, show |
| V9 | Grid on a TabSheet tab that is not selected: change items, select the tab |
| V10 | hide parent and Grid, change items, show parent (Grid stays hidden), show Grid |
| V11 | hide, remove, change items, add back hidden, show |
| V12 | hide, hide a column, add a column, show |
| V13 | hide, edit an item + refreshItem, add an item + refreshAll, show |
| V14 | hide, then page call p1, element call e1, scrollToIndex, page call p2, setItems, element call e2; show: `p1,e1,p2,e2`, all with the connector; then e3, p3 while visible |
| V15 | Grid in a Dialog: open, close and change items, open |
| V16 | Grid Pro created hidden on a click, shown, edited, hidden, shown, edited |

V16 creates its Grid Pro on a click, not with the view: without #10960 the
Grid Pro editor call is refused while the response is written, which stops
the whole UI and would fail every other case too.

## `/connector-visibility` (the other components with a connector)

The `Page.executeJs(Class)` calls with an element argument in
flow-components 25.4.0-rc4 (searched in the sources of the tag) are those of
Grid, TreeGrid and Grid Pro (covered above), and of ComboBox and
MultiSelectComboBox (`ComboBoxJs.resetConnector`), DatePicker, TimePicker,
Tabs (`addItemsChangedListener`) and VirtualList. These are the
definitions that vaadin/flow-components#10960 changed. Map also makes page
calls, but without an element argument, so they are not held.

| Case | What |
|---|---|
| C1 | ComboBox hidden from the start, element call in the constructor; shown, opened |
| C2 | ComboBox: hide, new items and value, probe call; show, value and items |
| C3 | lazy ComboBox (server-side filter) hidden from the start; show, type a filter |
| M1 | MultiSelectComboBox hidden from the start, values selected while hidden; show |
| D1 | DatePicker hidden from the start, de-DE: value formatted by the connector (`24.12.2026`) |
| D2 | DatePicker: hide, locale en-US and new value, show (`12/24/2026`) |
| T1 | TimePicker hidden from the start, en-US (`2:30 PM`) |
| T2 | TimePicker: hide, locale de-DE and new value, show (`14:30`) |
| B1 | Tabs hidden from the start; show, select, add a tab, select it |
| B2 | Tabs: hide, add a tab, select it, remove the first; show, select another |
| L1 | VirtualList hidden from the start |
| L2 | VirtualList: hide, new items, scrollToIndex(250), probe call; show |

C1 and M1 record `e1:undefined`: ComboBox sets up its connector with an
*element* call when it is attached, so an element call that the
application makes in the constructor, before the attach, runs first. This
is the same on 25.4.0-rc3 (Flow 25.4.0-rc2, without #27810), so it is not a
change of #27810. The test asserts it, so that a change of this order is
seen. Grid is different: its connector setup is a page call with an
`@OptionalElement` argument, which is sent at once.

## `/message-list-visibility` (component data while hidden)

MessageList sends its items and their text to the connector
(`MessageListJs`: setItems, addItems, setItemText, appendItemText), and
that data can be confidential. In 25.4.0-rc4 these are element calls, held
while the list is hidden. vaadin/flow-components#10891 (closed) explains why
they must stay element calls: page calls are sent even while a component
is hidden (`executeModuleJs` is not held), so connector page calls carry
only elements and settings, never items, text or templates. The test looks
for the SECRET-ML* markers in the initial page and in every UIDL response:
not sent while hidden, sent and shown after the list is shown.

| Case | What |
|---|---|
| ML1 | hidden from the start with an item |
| ML2 | hide, setItems |
| ML3 | hide, appendText twice (streaming), addItem; show: text and order |
| ML4 | the parent is hidden, setItems |
| ML5 | hide, setItems, remove; add back and show |
| ML6 | hide, setMarkdown(true), setItems with `**bold**`; shown as `<strong>` |
| ML7 | hide and show, then appendText still works |

## `/renderer-menu-visibility` (LitRenderer and ContextMenu)

The other two components that vaadin/flow-components#10891 keeps on element
calls because the calls can carry component data:

- LitRenderer sets its template with an element call on the container
  (`LitRendererJs.setCompiledLitRenderer`). The captures of a declared
  template (`$0`) travel in that call; the item properties go through the
  data channel of the container.
- ContextMenu installs its target connector with an element call on the
  target (`ContextMenuJs.initTargetConnector`); the menu items reach the
  browser when the menu is opened.

Markers (SECRET-LR*, SECRET-CM*) are checked as for MessageList.

| Case | What |
|---|---|
| LR1 | Grid with a declared LitRenderer (capture + item property), hidden from the start |
| LR2 | hide, add a LitRenderer column and new items, show |
| LR3 | a template function (`functions.pick`) calls the server after hide and show |
| LR4 | VirtualList with a LitRenderer, hidden from the start |
| LR5 | ComboBox with a LitRenderer, hidden from the start; shown, opened |
| CM1 | ContextMenu whose target is hidden from the start; show, right click, pick |
| CM2 | hide the target, `setOpenOnClick(true)`, show, left click opens |
| CM3 | hide and remove the target, add it back, show, right click opens |
| CM4 | add a checkable, checked item while the target is hidden; shown checked |
| CM5 | GridContextMenu on a Grid hidden from the start; right click on a row |

## Results on 2026-12-10, Vaadin 25.4.0-rc4 (production mode, strict)

- `PageCallsIT`: 21 of 21. Info: M `page: waiting | element: waiting |
  enabled: pong` (the answer for a disabled owner is dropped); N the
  never-shown disabled player stays `waiting` until shown, then
  `NOT_SUPPORTED`; I1/I3 do not run in the browser until the element is
  shown (the client runs no call for an element that is not bound).
- `GridVisibilityIT`: 16 of 16. No browser errors.
- `ConnectorVisibilityIT`: 12 of 12.
- `MessageListVisibilityIT`: 7 of 7. No marker is sent while its list is
  hidden.
- `RendererMenuVisibilityIT`: 10 of 10.

Negative control for LitRenderer and ContextMenu (`negative-control/renderer-menu`,
how to run it in its README): copies of the rc4 `LitRenderer` and
`ContextMenuBase` that send the renderer and the target connector setup as
page calls with an `@OptionalElement` argument, the change that
vaadin/flow-components#10891 warns against. Element calls were already held
while hidden before #27810, so the components rc3 control does not apply
here.

- LR1, LR2, LR4, LR5 fail with "sent while hidden": the template capture
  markers reach the browser while the Grid, VirtualList or ComboBox is
  hidden. So these cases catch the leak.
- LR3 passes: it checks only that a template function works, it has no
  marker.
- CM1–CM5 pass. The target connector call carries only the target element
  and the name of the open event. The menu and its items are attached to the
  UI only after the `vaadin-context-menu-before-open` round trip, so the
  items never reach the browser before the menu is opened, whatever kind of
  call installs the target connector. The menu also still works after the
  target is shown. There is no data that the CM cases could catch; they
  check that the menu works after hide and show.

Negative control: the same code with `flow-components-bom` 25.4.0-rc3 (Grid
without #10960) on Flow 25.4.0-rc4 (scratch copy, not in the branch):

- `GridVisibilityIT`: 16 of 16 fail. Every Grid case logs `TypeError: Cannot
  read properties of undefined (reading 'reset')`: the Grid's own element
  calls run before `GridJs.initConnector`, which is now queued behind them.
  V1 records `e1:undefined`: the application's element call runs before the
  connector exists. V16: Grid Pro can not be created.
- `PageCallsIT`: O (the same `reset` error) and both P cases fail.
- `ConnectorVisibilityIT`: 12 of 12 fail. The page logs `Cannot read
  properties of undefined (reading 'updateI18n')` (a DatePicker or
  TimePicker call that runs before its connector exists), which fails every
  case on the page. Also, DatePicker values are not formatted, and
  TimePicker and VirtualList record `e1:undefined`.

Old behaviour: the same code (without `pagecalls`, which needs
`@OptionalElement`) on 25.4.0-rc3 (Flow 25.4.0-rc2, before #27810):
`GridVisibilityIT` V14 fails, because the page calls `p1,p2` run while
the Grid is hidden; C1 and M1 give `e1:undefined` as on rc4.

So the tests catch the ordering regression that #10960 fixes.
