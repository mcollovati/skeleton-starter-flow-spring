# Order of JavaScript initializers and element calls

Cases for vaadin/flow#27792 (part of vaadin/flow#27771): when the browser
creates a new DOM element, the initializers added with
`Element.addJsInitializer` run before the other pending calls of the element.
On an element that the browser already has, everything runs in the order of
the Java calls.

- View: `/initializer-order` (`InitializerOrderView`, package `initializers`)
- Test: `InitializerOrderIT`, production mode, strict policy

Each step in the browser is written to a log, which the view shows at the
bottom right. The test compares the exact steps after each click, and checks
that there is no CSP violation and no unexpected console error.

## Cases

O1-O21 have the numbers of the cases on the branch
`demo/js-initializer-27771`. O6b and O22-O28 are new. The cases in **bold**
fail without #27792.

| Case | Expected with #27792 | Without it |
|---|---|---|
| O1 runs on attach | init | same |
| O2 hidden from the start, with a call | nothing is sent; when shown: init, call | same |
| O3 detach, attach in a later round trip | cleanup, then init | same |
| O4 move in one round trip | nothing runs | same |
| **O5 call, then detach; attach later** | init, call | call without the connector, init |
| **O6 call before `addJsInitializer`** | init, call | call without the connector, init |
| **O6b as O6, hidden from the start** | init, call | call without the connector, init |
| O7 registration removed | cleanup; no new run after detach and attach | same |
| O9 initializer returns a promise | error in the browser console | same |
| O10 initializer returns a number | error in the browser console | same |
| O11 page call with the element, after `addJsInitializer` | init, page call | same |
| **O11 page call with the element, before `addJsInitializer`** | init, page call | page call without the connector, init |
| O11 page call with `@OptionalElement` | page call without the connector, init | same |
| O13 call, then replace the initializer | call, old cleanup, new init | same |
| O14 call, then remove the initializer | call, cleanup | same |
| O15 component that replaces its initializer when a setting changes | works | same |
| O17 replace the initializer, then call | old cleanup, new init, call | same |
| O18 list argument changed later | nothing is sent; the next run gets the new content | same |
| O19 hidden parent | nothing is sent; when shown: init, call | same |
| O20 another element as an argument: visible | init with the element, call | same |
| O20 the same, other element hidden | init with the element, call; nothing of its content is sent | same |
| O20 the same, other element not attached | init with `null`, call; attaching it later runs nothing | same |
| O21 initializer that throws | error in the browser console, the call still runs | same |
| O22 initializers added in the constructor and in `onAttach` | constructor first, also after a new attach | same |
| **O23 call of a child, call of its parent, then the initializer of the child** | init, call of the child, call of the parent | both calls, init |
| **O24 calls between two initializers** | both inits, then the calls in order | in the order of the Java calls |
| O25 A replaced, call that uses B, B removed | cleanup A, init A2, call finds B, cleanup B; a later call finds A2 | same |
| O26 call that uses B, B removed, A replaced | call finds B, cleanup B, cleanup A, init A2 | same |
| O27 as O25, then detach; attach later | init A2, then the call, which does not find B | same |
| O28 call, then the first initializer, on an element that the browser has | call without the connector, init | same |

O25-O27 use one element with two independent initializers, A and B. Each step
of a case is in the same round trip. They come from the discussion that starts
at https://github.com/vaadin/flow/pull/27792#issuecomment-7553847876: the
framework can not know which call or cleanup belongs to which initializer, so
moving cleanups or initializers on an existing element breaks one case or
another. The final rule keeps the order of the Java calls there. In O27, B is
removed before the held call is sent, so no order can make that call find B.
O28 is the limit that the Javadoc describes: the order is only guaranteed for
a new DOM element.

O23 shows a side effect that the PR describes under Risks: the initializer
also runs before a call of another element that was made between the calls of
its own element.

## Differences from `demo/js-initializer-27771`

That branch tested #27792 together with #27793
(`addJsInitializer(Class, ...)`), which was closed without a merge. The cases
here use `addJsInitializer(JsFunction)`.

- O13 has another result: the first versions of #27792 also moved the old
  cleanup and the new initializer before the call. Since dd07fdf719, an
  element that the browser already has keeps the order of the Java calls.
- O9: a promise is an error now. #27793 accepted a cleanup from a promise.
- O15 uses `LabelBox`, a small component that works like the gauge of the
  demo.
- O17 has no pending promise, because initializers are synchronous.
- O20 with a hidden element works. With #27793 the call ran before the
  initializer.
- Not included, because they need #27793: 8 (rules of the consumer), 12
  (module that is loaded for the call) and 16 (async module function).
  `SnippetImportIT` in `js-definition-reachability/` has the cases for a
  snippet whose module is not loaded.

## Results (2026-12-28)

Flow `main` 17a677d79d, 25.5-SNAPSHOT, with and without the PR. The older PR
version is ea144cf643, the one that the comment above is about. It moved
initializers and cleanups on existing elements too.

| Build | `InitializerOrderIT` |
|---|---|
| `main` with #27792 430cf74ea8 | 30 of 30 pass |
| `main` | 24 of 30 pass; the 6 tests with `_27792` in the name fail |
| `main` with the older #27792 ea144cf643 | 27 of 30 pass; O13, O26 and O28 fail |
| 25.4.0-rc5 (the version of this branch) | 24 of 30 pass; the same 6 tests fail as on `main` |

- O26 shows the problem of the older version: the cleanup of B moved before
  the call, so the call did not find B (`cleanup B, cleanup A, init A2, call
  missing`).
- O25, with the steps in the order of the comment, also passed on the older
  version. There, a cleanup moved only when a new initializer came after it.
- O13 and O28 gave another order on the older version, not an error: the call
  ran after the new initializer and found it.

The other tests that depend on the call order pass on `main` with and without
the PR (84 of 84): `PageCallsIT`, `GridVisibilityIT`, `ConnectorVisibilityIT`,
`MessageListVisibilityIT`, `RendererMenuVisibilityIT` and `TriggerSnippetsIT`.
