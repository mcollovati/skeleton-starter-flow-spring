# Reproducer: nested `Signal.cached` returns old values (vaadin/flow#26131)

- Issue: https://github.com/vaadin/flow/issues/26131
- Fix: https://github.com/vaadin/flow/pull/26523 (branch `fix/cached-signal-refresh-nested-on-read`)

When a `Signal.cached` depends on another `Signal.cached` and no effect or
binding listens to it, `peek()` on the outer signal returns the old value after
the source changed:

```java
ValueSignal<Integer> source = new ValueSignal<>(1);
Signal<Integer> inner = Signal.cached(source.map(value -> value * 10));
Signal<Integer> outer = Signal.cached(Signal.computed(() -> inner.get() + 1));

outer.peek();          // 11
source.set(2);
outer.peek();          // expected 21, actual 11
```

The project is the Spring skeleton on `upstream/v25.5` (Vaadin 25.5-SNAPSHOT),
with no npm or extra tools.

## What is in the project

- `NestedCachedSignalCases`: 24 cases. Each case makes its own signals and
  fails with a message that says what was expected and what was seen. 18
  cases check the fix; 6 cases check problems raised in review comments on
  the PR (see the last table).
- `MainView` (route `/`):
  - "Issue example": the code above with buttons. Press "Read outer.peek()",
    then "source + 1", then "Read outer.peek()" again. Before the fix the
    second read shows `outer.peek() = 11, expected 21`. "Attach binding" adds a
    component with an effect on `outer`, to compare with a listener.
  - "Cases": a "Run" button and a result for each case, and "Run all cases"
    with a summary.
- `NestedCachedSignalTest` (browserless): clicks every "Run" button, the issue
  example and "Run all cases" in `MainView`, and checks for `PASS`.

## How to run

Without the fix (the published 25.5-SNAPSHOT, built from `main`):

```
./mvnw -U test               # browserless tests, 19 of 26 fail
./mvnw spring-boot:run       # open http://localhost:8080
```

With the fix: build `flow-server` from the PR branch, so that it replaces the
published 25.5-SNAPSHOT in your local Maven repository, then run the same
commands without `-U` (`-U` downloads the published snapshot again):

```
# in a Flow checkout, on the PR branch
mvn install -DskipTests -pl flow-server
```

`flow-server` is enough for the tests. To run the application in development
mode, install also the modules that the frontend build uses, so that they all
come from the same commit:

```
mvn install -DskipTests -pl flow-server,flow-build-tools,flow-plugins/flow-plugin-base,flow-plugins/flow-maven-plugin,flow-client -am
```

To go back to the published snapshot, run `./mvnw -U test` again.

## Cases and results

Results from 2026-12-11, with `flow-server` from four builds:

| Build | Tests that fail | Cases that fail |
|---|---|---|
| Before the fix: the published 25.5-SNAPSHOT of that day | 19 of 26 | 17 of 24 |
| First version of the PR, `f85741e3ba` | 6 of 26 | 5 of 24, all from review comments |
| PR with the first review fixes, `3ded6e3c45` | 2 of 26 | 1 of 24, `no-usage-source-back-to-old-value` |
| PR with the fix for the shared source, `09e7801e73` | 0 of 26 | 0 of 24 |

In the first five tables every case passes with all versions of the PR, so
they show only the result before the fix.

### Old values (the bug of #26131)

| Case | Expected | Before the fix |
|---|---|---|
| `single-level-control` | Control: one cached signal, `peek()` 10, then 20 | PASS |
| `peek-local-source` | Issue example, local `ValueSignal`: 11, then 21 | FAIL: got 11 after `source.set(2)` |
| `peek-shared-source` | Same with a `SharedValueSignal`: 11, then 21 | FAIL: got 11 after `source.set(2)` |
| `peek-three-levels` | Three cached levels: 22, then 42 | FAIL: got 22 after `source.set(2)` |
| `peek-after-binding-detached` | A component with an effect on `outer` is detached, `source.set(3)`, then `outer.peek()` in the click listener returns 31; after attach the label shows 31 | FAIL: `peek()` got 21 |
| `new-effect-after-change` | An effect created after `source.set(2)` reads 21 in its first run | FAIL: the effect ran twice, with 21 and then 11 |

### Effects and bindings

| Case | Expected | Before the fix |
|---|---|---|
| `attached-effect-follows` | Control: an attached effect runs with 11, 21, 31 | PASS |
| `reattach-after-change` | Detach, `source.set(2)`, attach: the effect runs again with 21 and then follows `source.set(3)` | PASS |
| `reattach-after-no-op-change` | Detach, change to a source value with the same result, attach: the effect does not run again | PASS |
| `effect-over-throwing-cached` | An effect that catches the exception of nested cached signals shows `10`, `error negative -1`, `error negative -2`, `null`, `20` | FAIL: `MissingSignalUsageException` after the first exception |
| `effect-constant-cached` | `Signal.effect(...)` over a cached signal that reads no signal throws `MissingSignalUsageException: Effect action must read at least one signal value.` | PASS |

`effect-constant-cached` checks that the fix does not hide this error. The
exception from the cached signal itself is also logged with a stack trace as an
uncaught exception of the effect; that log is expected.

### How often computations run

| Case | Expected | Before the fix |
|---|---|---|
| `no-op-change-not-recomputed` | A second read without changes runs nothing. After `source.set(11)` (same `% 10` value) the inner computation runs again and the outer does not | FAIL: the inner computation did not run again (old value) |
| `diamond-30-levels` | 91 cached signals in a diamond graph: each computation runs once per change (91, then 182 in total), in less than 5 s | FAIL: 91 after `source.set(2)`, nothing was computed again |
| `dependency-no-longer-read` | After the outer computation stops reading a cached dependency, that dependency is not computed again | FAIL: `outer.peek()` got the old value 1 instead of 0 |

### Exceptions

| Case | Expected | Before the fix |
|---|---|---|
| `inner-throws-outer-rethrows` | `outer.peek()` gives 1, `ArithmeticException("negative -1")`, `null`, `"negative -2"`, `"negative -3"`, 5 | FAIL: no exception after `source.set(-1)` |
| `read-fails-usage-denied` | Reading a cached signal that throws, while registering the usage is denied (internal `UsageTracker` API): the original `ArithmeticException` is thrown, not the `DeniedSignalUsageException` | PASS |

### Transactions and serialization

| Case | Expected | Before the fix |
|---|---|---|
| `aborted-transaction` | Inside a transaction that is rejected later, `outer.get()` returns 21; after the rejection `outer.peek()` returns 11 | FAIL: got 11 inside the transaction |
| `serialized-signals` | After Java serialization, the copy of `outer` returns 21 after `source.set(2)` on the copy, and the original still returns 11 | FAIL: the copy got 11 |

The 6 cases in these tables that pass before the fix check behavior that the
fix must keep.

### Review comments on PR #26523

These cases come from review threads that were open on 2026-12-11. Each case
expects the behavior that the comment asks for. Commit `3ded6e3c45` fixes the
first five. The last one comes from a later comment, and commit `09e7801e73`
fixes it.

| Case | Review comment | Expected | Before the fix | `f85741e3ba` | `3ded6e3c45` | `09e7801e73` |
|---|---|---|---|---|---|---|
| `stored-missing-usage-reader` | caalador, `AbstractSharedSignal.java:206`: no usage is registered for a cached signal that stored a `MissingSignalUsageException` after reading other signals | An effect that catches the exception runs again when `outer` recovers: `[missing signal usage, 42]` | FAIL: `[missing signal usage]` | FAIL: `[missing signal usage]` | PASS | PASS |
| `refresh-error-reaches-catch` | caalador, `CachedSignal.java:354`: an exception while refreshing a dependency skips the `try`/`catch` of the computation | `outer.peek()` returns the fallback -1, like `Signal.computed` with the same code, then 2 after the inner recovers | FAIL: old value 1 | FAIL: `MissingSignalUsageException` | PASS | PASS |
| `shared-conversion-error-recovers` | caalador, `AbstractSharedSignal.java:196`: the change applies to all shared signals, not only cached ones | An effect over a `SharedValueSignal` whose conversion fails runs again after `asInt.set(5)`: `[error, 5]` | FAIL: `[error]` | PASS | PASS | PASS |
| `denied-read-keeps-stored-exception` | review bot, `AbstractSharedSignal.java:210`: `addSuppressed` changes the exception stored in the cache | Three reads that are denied usage registration (internal `UsageTracker` API) have no suppressed exceptions (`[0, 0, 0]`); a plain `peek()` after them has none either | PASS: `[0, 0, 0]` | FAIL: `[1, 2, 3]`, the stored exception grows | PASS | PASS |
| `listener-after-no-usage-branch` | review bot thread on the dead effect: the dependent count of a cached signal stays too high when `revalidateAndListen()` throws (exists on main) | Effect over `cached(() -> enabled.peek() ? source.get() : 0)`, detached; `enabled.set(false)`, `source.set(2)`, attach again; then `enabled.set(true)`, `source.set(3)`: the last effect run reads 3 | FAIL: runs `[1]`, the attach throws `MissingSignalUsageException` | FAIL: same as before | PASS | PASS |
| `no-usage-source-back-to-old-value` | caalador, PR comment on the state stored when the computation reads no signal: a shared signal usage compares with the value it captured, so a source that goes back to that value reports no change | Effect over `cached(() -> enabled.peek() ? source.get() : 0)` with a `SharedValueSignal` source: `enabled.set(false)`, `source.set(2)`, then `enabled.set(true)`, `source.set(1)`: the effect runs `[1, missing signal usage, 1]` and `cached.peek()` returns 1 | FAIL: `source.set(2)` throws `MissingSignalUsageException` (the stuck listener of `listener-after-no-usage-branch`) | FAIL: same as before | FAIL: runs `[1, missing signal usage]`, `cached.peek()` throws `MissingSignalUsageException` | PASS |

What `3ded6e3c45` changes:

- A cached signal decides itself when a failed read registers a usage: only
  when it has a state, not by the exception type.
- When the computation reads no signal but a previous state exists, the
  `MissingSignalUsageException` is stored with the previous dependencies. The
  refresh no longer throws, the outer computation can catch the exception, and
  a listener waits for the next change of those dependencies.
- If starting to listen throws, the listener count goes down again.
- When registering the usage of a failed read is denied, the original exception
  is thrown with nothing attached, so the stored exception does not change.

What `09e7801e73` adds:

- While the stored state comes from a computation that read no signal, every
  read computes again, without asking the previous dependencies if they
  changed.
- A listener on that state waits for the next write to the previous
  dependencies, also a write that brings back the old value.
  `UsageTracker.Usage` has a new default method `onNextWrite()` for this.

Notes:

- `shared-conversion-error-recovers` already passed with `f85741e3ba`. The
  comment asked for a Flow test and a note in the PR description, because the
  change is visible outside cached signals.
- `listener-after-no-usage-branch` also fails on main. It fails only when the
  effect starts listening while the computation reads no signal (here, on
  attach). If the effect is already attached when the computation switches to
  that branch, the effect recovers also before the fix.
