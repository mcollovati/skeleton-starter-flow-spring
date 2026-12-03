# `@DomEvent` filters from the bundle under strict CSP

Cases for vaadin/flow#27023 (part of vaadin/flow#26961), and for
`setFilterByProperty(String)` from vaadin/flow#27635 (issue vaadin/flow#27634).
The `/dom-event-filters` view (`DomEventFilterView`) runs in production mode
with `vaadin.contentSecurityPolicy=strict` (the setting was called
`vaadin.csp` before). A `@DomEvent` filter that is not a property path used to
be compiled in the browser, so `strict` refused the listener. With #27023, the
build puts such filters into the bundle, and the browser runs them without
compiling anything.

## What it needs

Flow 25.5-SNAPSHOT from the PR branch under test (now vaadin/flow#27635),
installed with `flow-server`, `flow-client`, `flow-build-tools`,
`flow-maven-plugin`, `vaadin-spring` and `vaadin-dev-server`:

```
git fetch origin pull/27635/head:pr-27635
git switch --detach pr-27635
mvn install -DskipTests -pl flow-server,flow-client,flow-build-tools,flow-plugins/flow-plugin-base,flow-plugins/flow-maven-plugin,vaadin-spring,vaadin-dev-server -am
```

The project imports `flow-bom` before `vaadin-bom`, uses `vaadin-core`, and
builds the bundle with `flow-maven-plugin`, so only Flow and the free
components are needed. The other 25.5-SNAPSHOT artifacts (components, BOM)
must already be in the local repository. Build offline (`-o`), so Maven does
not replace the local snapshots with remote ones.

Run the tests with `mvn -o -Pit verify`. They use the installed Chrome through
Playwright, so no browser is downloaded. The application starts on port 8080;
to use another port, add
`-Dspring-boot.run.jvmArguments=-Dserver.port=<port> -Dit.baseUrl=http://localhost:<port>`.
To run next to another application, also change `it.jmxPort` (default 9793).

## Cases

Every test also checks that the page reported no Content Security Policy
violation and no console error or warning. A filter that the bundle does not
have would fall back to compiling, which the policy blocks and the client
reports, so a passing test also shows that the filter ran from the bundle.

| Case | What it checks | Expected |
|------|----------------|----------|
| Policy | the response of the view | `Content-Security-Policy` with a `script-src` nonce and no `unsafe-eval` |
| F1 | `keydown` with `filter = "event.key === 'Enter' && !event.repeat"`; `a`, then Enter held down (three keydowns), then `b` and Enter | one event for the held Enter, two in total |
| F2 | `click` with `filter = "element.dataset.enabled === 'true'"`; click while `false`, then the server sets `true` and the button is clicked again | only the second click is sent |
| F3 | `click` with `filter = "event.detail > 0 && !event.shiftKey"` and `@EventData` paths `event.detail`, `event.type`; Shift-click, then click | one event, with `detail=1 type=click` |
| F4 | `click` with `filter = "element.dataset.locked === 'yes'"` and `preventDefault = true` on a checkbox; click while locked, then unlock and click | locked: event sent and the checkbox stays unchecked; unlocked: no event and the checkbox is checked |
| F5 | `input` with `filter = "element.value.length >= 3"`, trailing debounce 300 ms, `@EventData("element.value")`; type `ab`, wait, type `cd` | nothing for `ab`; one event with `abcd` |
| F6 | an event type in another package (`org.vaadin.addon.events.AddonClickEvent`, `filter = "event.shiftKey === true"`); click, then Shift-click | one event |
| F7 | the same expression `event.button === 0` as the filter of one event type and as `@EventData` of another, both on one button | the filtered listener gets the click, the other gets `primary=true` |
| F8 | Flow's `KeyUpEvent`, whose filter is the path `event.key?.length` since vaadin/flow#27021 | the key-up is sent with its key |
| F9 | `setFilter("event.button === 0")` on a listener at runtime | `ContentSecurityPolicyViolationException`: #27023 does not change string filters set through the API. The view catches it, so nothing reaches the browser console. The listener was added before `setFilter`, so it stays registered without a filter, and a click reaches it |
| F10 | `click` with the property path `filter = "element.dataset.locked"` and `preventDefault = true` on a checkbox (review of vaadin/flow#27023: the server sends `(element.dataset.locked) && event.preventDefault()`, which the client compiled); click while locked, then remove the attribute and click | locked: event sent and the checkbox stays unchecked; unlocked: no event and the checkbox is checked |
| F11 | `setFilter("event.shiftKey").stopPropagation()` at runtime on a button inside an element with its own click listener; Shift-click, then click | `setFilter` is accepted (a path); Shift-click: the button gets it and the outer element does not; click: only the outer element gets it |

### `setFilterByProperty(String)` (vaadin/flow#27635)

All set at runtime on a listener of the view, under `strict`. The view shows
the outcome of each call and `getFilter()` next to the button.

| Case | What it checks | Expected |
|------|----------------|----------|
| F12 | `setFilterByProperty("event.shiftKey")`; click, then Shift-click | accepted, `getFilter()` is the path; only the Shift-click is sent |
| F13 | `setFilterByProperty("element.dataset?.locked").preventDefault()` on a checkbox; click while locked, then remove the attribute and click | locked: event sent and the checkbox stays unchecked; unlocked: no event and the checkbox is checked |
| F14 | `setFilterByProperty("element.firstElementChild?.dataset.on")`; click with a child without `data-on`, with no child at all, then with a child that has `data-on` | no event and no `TypeError` for the first two (`?.` stops the whole path at `null`); the third is sent |
| F15 | ten strings that are not a property path (`event.button === 0`, `""`, `" event.shiftKey"`, `window.name`, `this.value`, `event.key.length()`, `event['key']`, `event.`, `event..key`, `!event.shiftKey`) on a listener whose filter is `event.shiftKey` | each one throws `IllegalArgumentException`; the filter stays `event.shiftKey` and still works |
| F16 | `setFilterByProperty("event.shiftKey")`, then `setFilterByProperty(null)` | the filter is cleared: `getFilter()` is `null` and a plain click is sent |
| F17 | `setFilterExpression(altKey)` (a declared `DomEventFilter`), then `setFilterByProperty("event.shiftKey")` | the path replaces the declared filter: Alt-click is not sent, Shift-click is |
| F18 | `setFilterByProperty("event.shiftKey")`, then `setFilterExpression(altKey)` | the declared filter replaces the path: `getFilter()` is `null`, Shift-click is not sent, Alt-click is |
| F19 | `setFilterByProperty("event.shiftKey")`, then, after the listener is in the browser, `setFilterByProperty("event.altKey")` from a button | the browser gets the new filter: Shift-click is sent before the change and not after it, Alt-click is sent after it |

F9 and F11 still use the deprecated `setFilter(String)`, to show that it
behaves as before.

## Not covered

- The fallback for a filter that the bundle does not have (the browser compiles
  it, warns once, and with a blocking policy logs an error and does not send
  the event). In a production build every `@DomEvent` type on the class path is
  in the bundle, so this case needs a filter that changed after the bundle was
  built, which is a development-mode scenario.
- The dev loop fingerprint for bundled filters.

## Results

Run on 2026-12-03 against the head 36b8f9ffd1 of vaadin/flow#27635 (on main
31080fd9f3): all 20 tests pass, with no CSP violation and no console error or
warning. The message of F15 is: `'event.button === 0' is not a property
path, which is 'event' or 'element' followed by property names that each
start with '.' or '?.'. Declare other filters in a JsSnippets interface
and set them as a DomEventFilter.` Without the PR, the view does not compile,
because `setFilterByProperty` does not exist.

Run on 2026-11-16 against the PR head b110a78106: all 12 tests pass.

Against the earlier PR head cf05e7f365, F1-F9 pass and F10, F11 fail: the
browser blocks an `eval` (`script-src`) for the conditional side effect of the
path filter, so the event is not sent, and in F11 it is not stopped either.
b110a78106 includes the fix 3d869723f2.

Control against `main` at 991b9501eb (which has vaadin/flow#27021 but not
this PR): all 10 tests fail, because creating the view already throws
`CspViolationException` (now `ContentSecurityPolicyViolationException`) for the first `@DomEvent` filter that is not a path.

The build writes the compiled bundle to `src/main/bundles/`. Delete that folder
when you switch between Flow versions.
