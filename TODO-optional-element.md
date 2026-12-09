# To do: show `@OptionalElement` for connectors

Proposal from 2026-12-09, not done yet. Flow #27810 (and flow-components
#10960 for the Vaadin components) added `@OptionalElement`. The demo does not
show it yet.

## Why the current connectors do not need it

- Sparkline (step 4): `init(Element, values)` and `update(Element, values)`
  are both page calls (`executeModuleJs`). The sparkline element owns both, so
  they are held while it is hidden and keep their order. `init` carries the
  values, so it must be held: `@OptionalElement` would be wrong there.
- Gauge of the in-house add-on (step 10): the same. `init` and `setValue` are
  page calls owned by the gauge element, made in `onAttach` in that order. No
  call is made on the element itself.
- On 25.5-SNAPSHOT the dashboard works in all checked states.

## When it is needed

A component makes calls on its element (`getElement().executeJs(...)`,
`callJsFunction`) that need the connector. A connector setup made through the
page with the element as a parameter now waits for that element and is queued
behind those calls. Before, it ran first. `@OptionalElement` on the element
parameter sends the setup at once, ahead of them, also while the element is
hidden. So the setup must carry only the element and settings, never data.

Other rules:

- Through the page, the first element parameter without `@OptionalElement`
  owns the call.
- Page calls refuse a method with two element parameters and no
  `@OptionalElement`.

## Proposal

1. Add-on, step 10:
   - The gauge `setValue` becomes an element call. It needs the connector,
     and can be made before the gauge is attached.
   - `init` keeps only the formatter, with `@OptionalElement Element gauge`.
   - The dashboard gets a gauge that starts hidden and a button that shows
     it.
   - Show the failure without the annotation first, then the fix.
2. Video 5: one slide on the `GaugeConnector` diff with the annotation.
   Captions:
   - Through the page, the first element parameter owns the call, which waits
     while that element is hidden.
   - A setup call that must run first marks the element with
     `@OptionalElement`.
   - That call is sent even while the element is hidden, so no data in it.

   Add a "Good to know" line about two element parameters.
3. Video 3a: a caption on the sparkline slide: "`init` carries the values, so
   it waits until the sparkline is visible. No annotation is needed."
4. README: the step 10 row, the results and the video 5 length.

This changes step 10 and every later commit: rewrite the history, force-push
the branch and the tags, and re-record videos 3a and 5.
