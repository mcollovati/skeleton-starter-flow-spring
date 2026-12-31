# Reproducer: DetachEvent.getUI() throws when a component was removed during the same detach

Issue: [vaadin/flow#20685](https://github.com/vaadin/flow/issues/20685).
Fix: [vaadin/flow#28136](https://github.com/vaadin/flow/pull/28136).

A detach listener removes a component that is part of the same detach, for
example a view that closes its dialog when the page is refreshed. The detach
listeners of the removed component run later, and `event.getUI()` and
`event.getSession()` throw there.

`Dialog.close()` removes the dialog immediately up to Vaadin 24.10. Since 25.0
it waits for the browser first. So the code of the issue fails on 24.10 but not
on 25.4, while `removeFromParent()` fails on both tested versions.

## The app

- `CaseView` (`/case/<case>/<run>`) has one case per value of `DetachCase`.
  "open" prepares the case. "remove", "navigate", "invalidate" (the session) or
  a refresh detaches the components.
- `PreservedView` (`/preserved/<run>`) has an open dialog and
  `@PreserveOnRefresh`.
- `/results?run=<run>` shows what the detach listeners got. `<run>` is any
  text that you choose.

The same sources run on Vaadin 25.4.1 (`pom.xml`) and 24.10.16 (`pom-24.xml`).

## Manual steps

1. `mvn -f pom-24.xml spring-boot:run`
2. Open http://localhost:8080/case/ISSUE_DIALOG_CLOSE/a and click "open".
3. Refresh the page.
4. Open http://localhost:8080/results?run=a

Expected: `dialog hook: ok`. Actual on 24.10.16:
`error handler: NoSuchElementException`.

With `mvn spring-boot:run` (25.4.1), use the case `DIALOG_REMOVE`. Expected:
`getUI=ok getSession=ok` for `inner` and `dialog`. Actual: `exception`.

## Automated tests

```
mvn clean verify -Pit
mvn -f pom-24.xml clean verify -Pit
```

`DetachEventUiIT` uses Chromium with Playwright for Java, which downloads its
own browser on the first run. For another port, set the `PORT` environment
variable and `-Dit.base.url=http://localhost:<port>/`.

Results on 2026-12-31, production build. Only `flow-server` is replaced in the
columns with the fix.

| Test | 25.4.1 | 25.4.1 + fix | 24.10.16 | 24.10.16 + fix |
|---|---|---|---|---|
| `issue_dialogClose_refresh` | pass | pass | **fails** | pass |
| `issue_dialogClose_navigate` | pass | pass | pass | pass |
| `dialogRemoved_refresh` | **fails** | pass | **fails** | pass |
| `dialogRemoved_navigate` | pass | pass | pass | pass |
| `dialogRemoved_sessionInvalidated` | **fails** | pass | **fails** | pass |
| `modalDialogRemoved_refresh` | **fails** | pass | **fails** | pass |
| `notification_refresh` | pass | pass | pass | pass |
| `siblingRemoved_pageStaysOpen` | **fails** | pass | **fails** | pass |
| `componentRemovesItself_pageStaysOpen` | **fails** | pass | **fails** | pass |
| `control_*` (5 tests) | pass | pass | pass | pass |
| `storedEvents_readAfterDetach` | fails | pass | fails | pass |

- The `control_*` tests check what must not change: a normal detach, a detach
  listener of the UI, a dialog closed by the user, a component moved to
  another parent during the detach, and `@PreserveOnRefresh`.
- `storedEvents_readAfterDetach` shows a change of behavior and not a bug.
  When the application keeps the `DetachEvent` and reads it after the detach,
  it gets the old UI with the fix and an exception without it. `AttachEvent`
  throws in both.
- The 25.4.1 results are the same with `return super.getUI();` instead of
  `return getSource().getUIOrThrow();` in the last line of the fix. 24.10 was
  tested only with `super.getUI()`, because `getUIOrThrow()` is new in 25.4.

## Test the fix

1. In a clone of vaadin/flow (for 24.10.16, use the tag `24.10.20`):

   ```
   git switch --detach 25.4.1
   curl -L https://github.com/vaadin/flow/pull/28136.diff | git apply --include='flow-server/src/main/*'
   ```

   For 24.10, also replace `return getSource().getUIOrThrow();` with
   `return super.getUI();` in `DetachEvent`.

2. In `flow-server/pom.xml`, set the parent version to `25.4.1`, add an empty
   `<relativePath/>` to the parent, add
   `<version>25.4.1-pr-28136</version>` below the parent, and replace
   `${project.version}` with `25.4.1`. Then:

   ```
   mvn -f flow-server/pom.xml install -Dmaven.test.skip=true
   ```

3. In this project:

   ```
   mvn clean verify -Pit -Dflow-server.version=25.4.1-pr-28136
   ```
