package org.vaadin.example;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.signals.DeniedSignalUsageException;
import com.vaadin.flow.signals.MissingSignalUsageException;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.impl.UsageTracker;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.flow.signals.shared.SharedNodeSignal;
import com.vaadin.flow.signals.shared.SharedValueSignal;

/**
 * Cases for vaadin/flow#26131 and PR vaadin/flow#26523: a cached signal that
 * depends on another cached signal.
 * <p>
 * Each case builds its own signals, so the cases do not affect each other. A
 * case returns a short text with what it saw, or throws {@link CaseFailure}
 * when the result is wrong. Cases that need an attached component get a host
 * that is attached to the UI.
 */
public final class NestedCachedSignalCases {

    /** What a case is about. */
    public enum Group {
        /** The bug of #26131: a read returns an old value. */
        STALE_READ,
        /** Effects and bindings over nested cached signals. */
        EFFECT,
        /** How often computations run. */
        COST,
        /** Exceptions thrown by a computation. */
        EXCEPTION,
        /** Transactions and serialization. */
        STATE,
        /** Problems raised in open review comments on PR #26523. */
        REVIEW
    }

    @FunctionalInterface
    public interface CaseBody extends Serializable {
        String run(HasComponents host) throws Exception;
    }

    public record SignalCase(String id, Group group, String title,
            String expected, CaseBody body) implements Serializable {
    }

    /** A case saw a wrong result. */
    public static final class CaseFailure extends RuntimeException {
        CaseFailure(String message) {
            super(message);
        }
    }

    private NestedCachedSignalCases() {
    }

    public static List<SignalCase> all() {
        return List.of(
                // --- Stale reads (the bug of #26131) ---
                new SignalCase("single-level-control", Group.STALE_READ,
                        "Control: one cached signal, no listener",
                        "peek() returns 10, then 20 after source.set(2)",
                        NestedCachedSignalCases::singleLevelControl),
                new SignalCase("peek-local-source", Group.STALE_READ,
                        "Issue example: cached over cached, local ValueSignal source",
                        "outer.peek() returns 11, then 21 after source.set(2)",
                        NestedCachedSignalCases::peekLocalSource),
                new SignalCase("peek-shared-source", Group.STALE_READ,
                        "Cached over cached, SharedValueSignal source",
                        "outer.peek() returns 11, then 21 after source.set(2)",
                        NestedCachedSignalCases::peekSharedSource),
                new SignalCase("peek-three-levels", Group.STALE_READ,
                        "Three levels of cached signals",
                        "third.peek() returns 22, then 42 after source.set(2)",
                        NestedCachedSignalCases::peekThreeLevels),
                new SignalCase("peek-after-binding-detached",
                        Group.STALE_READ,
                        "Read in a listener while the binding is detached",
                        "outer.peek() returns 31 after the component is detached and source.set(3)",
                        NestedCachedSignalCases::peekAfterBindingDetached),
                new SignalCase("new-effect-after-change", Group.STALE_READ,
                        "New effect created after the source changed",
                        "the first run of a new effect reads 21, not 11",
                        NestedCachedSignalCases::newEffectAfterChange),

                // --- Effects ---
                new SignalCase("attached-effect-follows", Group.EFFECT,
                        "Control: attached effect follows every change",
                        "effect runs with 11, 21, 31",
                        NestedCachedSignalCases::attachedEffectFollows),
                new SignalCase("reattach-after-change", Group.EFFECT,
                        "Detach, change the source, attach again",
                        "effect runs again with 21 on attach, then with 31",
                        NestedCachedSignalCases::reattachAfterChange),
                new SignalCase("reattach-after-no-op-change", Group.EFFECT,
                        "Detach, change the source to a value with the same result, attach",
                        "effect does not run again",
                        NestedCachedSignalCases::reattachAfterNoOpChange),
                new SignalCase("effect-over-throwing-cached", Group.EFFECT,
                        "Effect over nested cached signals that throw and recover",
                        "effect shows 10, error -1, error -2, null, 20",
                        NestedCachedSignalCases::effectOverThrowingCached),
                new SignalCase("effect-constant-cached", Group.EFFECT,
                        "Effect that reads a cached signal without dependencies",
                        "Signal.effect(...) throws MissingSignalUsageException: \"Effect action must read at least one signal value.\"",
                        NestedCachedSignalCases::effectConstantCached),

                // --- Cost ---
                new SignalCase("no-op-change-not-recomputed", Group.COST,
                        "Inner value is the same after a change",
                        "inner runs again, outer does not; a second read runs nothing",
                        NestedCachedSignalCases::noOpChangeNotRecomputed),
                new SignalCase("diamond-30-levels", Group.COST,
                        "Diamond graph, 30 levels (91 cached signals)",
                        "each computation runs once per change (91, then 182), well under 5 s",
                        NestedCachedSignalCases::diamond30Levels),
                new SignalCase("dependency-no-longer-read", Group.COST,
                        "Cached dependency that the computation no longer reads",
                        "the unread dependency is not computed again",
                        NestedCachedSignalCases::dependencyNoLongerRead),

                // --- Exceptions ---
                new SignalCase("inner-throws-outer-rethrows",
                        Group.EXCEPTION,
                        "Inner cached signal throws, then returns null, then throws again",
                        "outer.peek(): 1, ArithmeticException \"negative -1\", null, \"negative -2\", \"negative -3\", 5",
                        NestedCachedSignalCases::innerThrowsOuterRethrows),
                new SignalCase("read-fails-usage-denied", Group.EXCEPTION,
                        "Read throws and registering the usage is denied (internal UsageTracker API)",
                        "the original ArithmeticException is thrown, not the DeniedSignalUsageException",
                        NestedCachedSignalCases::readFailsUsageDenied),

                // --- State ---
                new SignalCase("aborted-transaction", Group.STATE,
                        "Change in a transaction that is rejected",
                        "outer.get() returns 21 inside, outer.peek() returns 11 after the rejection",
                        NestedCachedSignalCases::abortedTransaction),
                new SignalCase("serialized-signals", Group.STATE,
                        "Nested cached signals after Java serialization",
                        "the deserialized outer.peek() returns 21 after source.set(2)",
                        NestedCachedSignalCases::serializedSignals),

                // --- Open review comments on PR #26523 ---
                new SignalCase("stored-missing-usage-reader", Group.REVIEW,
                        "Reader of a cached signal that stored a MissingSignalUsageException (caalador, AbstractSharedSignal.java:206)",
                        "an effect that catches the exception runs again when the outer signal recovers: [missing signal usage, 42]",
                        NestedCachedSignalCases::storedMissingUsageReader),
                new SignalCase("refresh-error-reaches-catch", Group.REVIEW,
                        "Failed refresh of a dependency reaches the try/catch of the computation (caalador, CachedSignal.java:354)",
                        "outer.peek() returns the fallback -1 like Signal.computed does, then 2 after the inner recovers",
                        NestedCachedSignalCases::refreshErrorReachesCatch),
                new SignalCase("shared-conversion-error-recovers",
                        Group.REVIEW,
                        "Effect over a SharedValueSignal whose conversion fails (caalador, AbstractSharedSignal.java:196)",
                        "the effect runs again when the value becomes valid: [error, 5]",
                        NestedCachedSignalCases::sharedConversionErrorRecovers),
                new SignalCase("denied-read-keeps-stored-exception",
                        Group.REVIEW,
                        "Denied reads do not change the stored exception (review bot, AbstractSharedSignal.java:210)",
                        "no read adds suppressed exceptions to the stored exception: [0, 0, 0], a plain peek() has none",
                        NestedCachedSignalCases::deniedReadKeepsStoredException),
                new SignalCase("listener-after-no-usage-branch", Group.REVIEW,
                        "Effect after the cached signal used a branch that reads no signal (stuck listener, exists on main)",
                        "after the cached signal reads signals again, the effect follows source.set(3)",
                        NestedCachedSignalCases::listenerAfterNoUsageBranch),
                new SignalCase("no-usage-source-back-to-old-value",
                        Group.REVIEW,
                        "Shared source goes back to its old value after a branch that reads no signal (caalador, PR comment on the withoutUsage state)",
                        "the effect runs [1, missing signal usage, 1] and cached.peek() returns 1 after source.set(1)",
                        NestedCachedSignalCases::noUsageSourceBackToOldValue));
    }

    // ------------------------------------------------------------------
    // Stale reads
    // ------------------------------------------------------------------

    private static String singleLevelControl(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> cached = Signal.cached(source.map(v -> v * 10));

        same(10, cached.peek(), "first peek");
        source.set(2);
        same(20, cached.peek(), "peek after source.set(2)");
        return "10 -> 20";
    }

    private static String peekLocalSource(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal
                .cached(Signal.computed(() -> inner.get() + 1));

        same(11, outer.peek(), "first peek");
        source.set(2);
        same(21, outer.peek(), "peek after source.set(2)");
        return "11 -> 21";
    }

    private static String peekSharedSource(HasComponents host) {
        SharedValueSignal<Integer> source = new SharedValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);

        same(11, outer.peek(), "first peek");
        source.set(2);
        same(21, outer.peek(), "peek after source.set(2)");
        return "11 -> 21";
    }

    private static String peekThreeLevels(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> first = Signal.cached(() -> source.get() * 10);
        Signal<Integer> second = Signal.cached(() -> first.get() + 1);
        Signal<Integer> third = Signal.cached(() -> second.get() * 2);

        same(22, third.peek(), "first peek");
        source.set(2);
        same(42, third.peek(), "peek after source.set(2)");
        return "22 -> 42";
    }

    private static String peekAfterBindingDetached(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);

        Span label = new Span();
        Signal.effect(label, () -> label.setText(String.valueOf(outer.get())));
        host.add(label);
        same("11", label.getText(), "label after attach");

        source.set(2);
        same("21", label.getText(), "label while attached");

        host.remove(label);
        source.set(3);
        same(31, outer.peek(), "peek while the label is detached");

        host.add(label);
        same("31", label.getText(), "label after attach again");
        return "label 11, 21; detached peek 31; label 31";
    }

    private static String newEffectAfterChange(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);

        same(11, outer.peek(), "first peek");
        source.set(2);

        List<Integer> runs = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> runs.add(outer.get()));
        host.add(label);
        same(List.of(21), runs, "effect runs");
        return "first effect run read " + runs.get(0);
    }

    // ------------------------------------------------------------------
    // Effects
    // ------------------------------------------------------------------

    private static String attachedEffectFollows(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);

        List<Integer> runs = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> runs.add(outer.get()));
        host.add(label);
        source.set(2);
        source.set(3);
        same(List.of(11, 21, 31), runs, "effect runs");
        return "runs " + runs;
    }

    private static String reattachAfterChange(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);

        List<Integer> runs = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> runs.add(outer.get()));
        host.add(label);
        same(List.of(11), runs, "runs after attach");

        host.remove(label);
        source.set(2);
        host.add(label);
        same(List.of(11, 21), runs, "runs after attach again");

        source.set(3);
        same(List.of(11, 21, 31), runs,
                "runs after source.set(3), the effect must stay active");
        return "runs " + runs;
    }

    private static String reattachAfterNoOpChange(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v % 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);

        List<Integer> runs = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> runs.add(outer.get()));
        host.add(label);

        host.remove(label);
        source.set(11);
        host.add(label);
        same(List.of(2), runs,
                "runs, 11 % 10 is the same value as 1 % 10");
        return "runs " + runs;
    }

    private static String effectOverThrowingCached(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(() -> {
            int value = source.get();
            if (value < 0) {
                throw new ArithmeticException("negative " + value);
            }
            return value == 0 ? null : value * 10;
        });
        Signal<Integer> outer = Signal.cached(() -> inner.get());

        Span label = new Span();
        Signal.effect(label, () -> {
            String text;
            try {
                text = String.valueOf(outer.get());
            } catch (ArithmeticException e) {
                text = "error " + e.getMessage();
            }
            label.setText(text);
        });
        host.add(label);

        List<String> seen = new ArrayList<>();
        seen.add(label.getText());
        for (int value : new int[] { -1, -2, 0, 2 }) {
            source.set(value);
            seen.add(label.getText());
        }
        same(List.of("10", "error negative -1", "error negative -2", "null",
                "20"), seen, "label texts");
        return "label " + seen;
    }

    private static String effectConstantCached(HasComponents host) {
        Signal<String> constant = Signal.cached(() -> "const");
        Span label = new Span();
        host.add(label);

        MissingSignalUsageException thrown = expectThrows(
                MissingSignalUsageException.class,
                () -> Signal.effect(label, () -> constant.get()),
                "Signal.effect(...)");
        same("Effect action must read at least one signal value.",
                thrown.getMessage(), "message");
        return "thrown: " + thrown.getMessage();
    }

    // ------------------------------------------------------------------
    // Cost
    // ------------------------------------------------------------------

    private static String noOpChangeNotRecomputed(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        AtomicInteger innerRuns = new AtomicInteger();
        AtomicInteger outerRuns = new AtomicInteger();
        Signal<Integer> inner = Signal.cached(() -> {
            innerRuns.incrementAndGet();
            return source.get() % 10;
        });
        Signal<Integer> outer = Signal.cached(() -> {
            outerRuns.incrementAndGet();
            return inner.get() + 1;
        });

        same(2, outer.peek(), "first peek");
        same(List.of(1, 1), List.of(innerRuns.get(), outerRuns.get()),
                "[inner runs, outer runs] after the first peek");

        same(2, outer.peek(), "second peek");
        same(List.of(1, 1), List.of(innerRuns.get(), outerRuns.get()),
                "[inner runs, outer runs] after a second peek without changes");

        source.set(11);
        same(2, outer.peek(), "peek after source.set(11)");
        same(List.of(2, 1), List.of(innerRuns.get(), outerRuns.get()),
                "[inner runs, outer runs] after source.set(11)");
        return "inner runs 2, outer runs 1";
    }

    private static String diamond30Levels(HasComponents host) {
        int depth = 30;
        int perChange = 1 + 3 * depth;
        ValueSignal<Integer> source = new ValueSignal<>(1);
        AtomicInteger runs = new AtomicInteger();

        Signal<Integer> level = Signal.cached(() -> {
            runs.incrementAndGet();
            return source.get();
        });
        for (int i = 0; i < depth; i++) {
            Signal<Integer> previous = level;
            Signal<Integer> left = Signal.cached(() -> {
                runs.incrementAndGet();
                return previous.get() + 1;
            });
            Signal<Integer> right = Signal.cached(() -> {
                runs.incrementAndGet();
                return previous.get() + 2;
            });
            level = Signal.cached(() -> {
                runs.incrementAndGet();
                return (left.get() + right.get()) % 1000;
            });
        }
        Signal<Integer> top = level;

        long start = System.nanoTime();
        int first = top.peek();
        same(perChange, runs.get(), "runs after the first peek");

        top.peek();
        same(perChange, runs.get(), "runs after a peek without changes");

        source.set(2);
        int second = top.peek();
        same(2 * perChange, runs.get(), "runs after source.set(2)");
        check(first != second,
                "top value did not change after source.set(2): " + second);

        Duration took = Duration.ofNanos(System.nanoTime() - start);
        check(took.compareTo(Duration.ofSeconds(5)) < 0,
                "took " + took.toMillis() + " ms");
        return "runs " + perChange + " + " + perChange + ", top " + first
                + " -> " + second + ", " + took.toMillis() + " ms";
    }

    private static String dependencyNoLongerRead(HasComponents host) {
        ValueSignal<Boolean> flag = new ValueSignal<>(false);
        ValueSignal<Integer> source = new ValueSignal<>(1);
        AtomicInteger innerRuns = new AtomicInteger();

        Signal<Boolean> cachedFlag = Signal.cached(() -> flag.get());
        Signal<Integer> inner = Signal.cached(() -> {
            innerRuns.incrementAndGet();
            return source.get();
        });
        Signal<Integer> outer = Signal
                .cached(() -> cachedFlag.get() ? 0 : inner.get());

        same(1, outer.peek(), "first peek");
        same(1, innerRuns.get(), "inner runs after the first peek");

        flag.set(true);
        source.set(2);
        same(0, outer.peek(), "peek after flag.set(true), source.set(2)");
        same(1, innerRuns.get(),
                "inner runs, the outer computation no longer reads inner");
        return "outer 1 -> 0, inner runs 1";
    }

    // ------------------------------------------------------------------
    // Exceptions
    // ------------------------------------------------------------------

    private static String innerThrowsOuterRethrows(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(() -> {
            int value = source.get();
            if (value < 0) {
                throw new ArithmeticException("negative " + value);
            }
            return value == 0 ? null : value;
        });
        Signal<Integer> outer = Signal.cached(() -> inner.get());

        same(1, outer.peek(), "first peek");

        source.set(-1);
        same("negative -1", expectThrows(ArithmeticException.class,
                outer::peek, "peek after source.set(-1)").getMessage(),
                "message");

        source.set(0);
        same(null, outer.peek(), "peek after source.set(0)");

        source.set(-2);
        same("negative -2", expectThrows(ArithmeticException.class,
                outer::peek, "peek after source.set(-2)").getMessage(),
                "message");

        source.set(-3);
        same("negative -3", expectThrows(ArithmeticException.class,
                outer::peek, "peek after source.set(-3)").getMessage(),
                "message");

        source.set(5);
        same(5, outer.peek(), "peek after source.set(5)");
        return "1, negative -1, null, negative -2, negative -3, 5";
    }

    private static String readFailsUsageDenied(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(-1);
        Signal<Integer> cached = Signal.cached(() -> {
            if (source.get() < 0) {
                throw new ArithmeticException("negative");
            }
            return source.get();
        });
        DeniedSignalUsageException denied = new DeniedSignalUsageException(
                "denied");

        ArithmeticException thrown = expectThrows(ArithmeticException.class,
                () -> UsageTracker.track(cached::get, usage -> {
                    throw denied;
                }), "reading the cached signal");
        return "ArithmeticException \"" + thrown.getMessage() + "\"";
    }

    // ------------------------------------------------------------------
    // State
    // ------------------------------------------------------------------

    private static String abortedTransaction(HasComponents host) {
        SharedValueSignal<Integer> source = new SharedValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);

        same(11, outer.peek(), "first peek");

        Integer[] inside = new Integer[1];
        Signal.runInTransaction(() -> {
            source.set(2);
            inside[0] = outer.get();
            // Fails, so the transaction is rejected
            source.verifyValue(3);
        });
        same(21, inside[0], "outer.get() inside the transaction");
        same(11, outer.peek(), "peek after the rejected transaction");
        return "inside 21, after 11";
    }

    private record SerializedPair(ValueSignal<Integer> source,
            Signal<Integer> outer) implements Serializable {
    }

    private static String serializedSignals(HasComponents host)
            throws Exception {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal.cached(() -> inner.get() + 1);
        same(11, outer.peek(), "first peek");

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(new SerializedPair(source, outer));
        }
        SerializedPair copy;
        try (ObjectInputStream in = new ObjectInputStream(
                new ByteArrayInputStream(bytes.toByteArray()))) {
            copy = (SerializedPair) in.readObject();
        }

        same(11, copy.outer().peek(), "peek on the copy");
        copy.source().set(2);
        same(21, copy.outer().peek(), "peek on the copy after source.set(2)");
        same(11, outer.peek(), "peek on the original");
        return "copy 11 -> 21, original 11, " + bytes.size() + " bytes";
    }

    // ------------------------------------------------------------------
    // Open review comments on PR #26523
    // ------------------------------------------------------------------

    private static String storedMissingUsageReader(HasComponents host) {
        ValueSignal<Integer> a = new ValueSignal<>(1);
        ValueSignal<Integer> other = new ValueSignal<>(0);
        Signal<Integer> noUsage = Signal.cached(() -> 5);
        // Reads a, and stores the exception of noUsage while a > 0
        Signal<Integer> outer = Signal
                .cached(() -> a.get() > 0 ? noUsage.get() : 42);

        List<Object> seen = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> {
            other.get();
            try {
                seen.add(outer.get());
            } catch (MissingSignalUsageException e) {
                seen.add("missing signal usage");
            }
        });
        host.add(label);
        same(List.of("missing signal usage"), seen, "effect runs after attach");

        a.set(0);
        same(42, outer.peek(), "outer.peek() after a.set(0)");
        same(List.of("missing signal usage", 42), seen, "effect runs after a.set(0)");
        return "effect runs " + seen;
    }

    private static String refreshErrorReachesCatch(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        // Reads no signal at all when the source is not positive
        Signal<Integer> inner = Signal
                .cached(() -> source.peek() > 0 ? source.get() : 0);
        ValueSignal<Integer> fallback = new ValueSignal<>(-1);
        Signal<Integer> computed = Signal.computed(() -> {
            try {
                return inner.get();
            } catch (MissingSignalUsageException e) {
                return fallback.get();
            }
        });
        Signal<Integer> outer = Signal.cached(computed);

        same(1, outer.peek(), "first peek");

        source.set(-1);
        same(-1, computed.peek(),
                "Signal.computed(...).peek() after source.set(-1), for comparison");
        Object result;
        try {
            result = outer.peek();
        } catch (RuntimeException e) {
            result = e.getClass().getSimpleName();
        }
        same(-1, result, "cached outer.peek() after source.set(-1)");

        source.set(2);
        same(2, outer.peek(), "peek after source.set(2)");
        return "1, fallback -1, 2";
    }

    private static String sharedConversionErrorRecovers(HasComponents host) {
        SharedNodeSignal node = new SharedNodeSignal();
        node.asValue(String.class).set("abc");
        SharedValueSignal<Integer> asInt = node.asValue(Integer.class);
        ValueSignal<Integer> other = new ValueSignal<>(0);

        List<Object> seen = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> {
            other.get();
            try {
                seen.add(asInt.get());
            } catch (RuntimeException e) {
                seen.add("error");
            }
        });
        host.add(label);
        same(List.of("error"), seen, "effect runs after attach");

        asInt.set(5);
        same(List.of("error", 5), seen, "effect runs after asInt.set(5)");
        return "effect runs " + seen;
    }

    private static String deniedReadKeepsStoredException(HasComponents host) {
        ValueSignal<Integer> source = new ValueSignal<>(-1);
        Signal<Integer> cached = Signal.cached(() -> {
            if (source.get() < 0) {
                throw new ArithmeticException("negative");
            }
            return source.get();
        });

        List<Integer> suppressedPerRead = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            DeniedSignalUsageException denied = new DeniedSignalUsageException(
                    "denied " + i);
            ArithmeticException thrown = expectThrows(
                    ArithmeticException.class,
                    () -> UsageTracker.track(cached::get, usage -> {
                        throw denied;
                    }), "denied read " + i);
            suppressedPerRead.add(thrown.getSuppressed().length);
        }
        ArithmeticException plain = expectThrows(ArithmeticException.class,
                cached::peek, "plain peek()");

        same(List.of(0, 0, 0), suppressedPerRead,
                "suppressed exceptions per denied read");
        same(0, plain.getSuppressed().length,
                "suppressed exceptions on a plain peek() after the denied reads");
        return "suppressed per denied read " + suppressedPerRead
                + ", plain peek 0";
    }

    private static String listenerAfterNoUsageBranch(HasComponents host) {
        ValueSignal<Boolean> enabled = new ValueSignal<>(true);
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> cached = Signal
                .cached(() -> enabled.peek() ? source.get() : 0);

        List<Object> seen = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> {
            try {
                seen.add(cached.get());
            } catch (MissingSignalUsageException e) {
                seen.add("missing signal usage");
            }
        });
        host.add(label);
        host.remove(label);

        // The next computation takes the branch that reads no signal, and the
        // effect starts listening again at that moment
        enabled.set(false);
        source.set(2);
        String duringNoUsage = "no exception";
        try {
            host.add(label);
        } catch (RuntimeException e) {
            duringNoUsage = e.getClass().getSimpleName();
        }
        List<Object> afterNoUsage = List.copyOf(seen);

        enabled.set(true);
        source.set(3);
        same(3, cached.peek(), "cached.peek() after source.set(3)");
        check(!seen.isEmpty() && Objects.equals(3, seen.get(seen.size() - 1)),
                "effect runs: expected the last run to read 3, got " + seen
                        + " (attach while no signal is read: "
                        + duringNoUsage + ", runs then " + afterNoUsage
                        + ")");
        return "effect runs " + seen + "; attach while no signal is read: "
                + duringNoUsage;
    }

    private static String noUsageSourceBackToOldValue(HasComponents host) {
        ValueSignal<Boolean> enabled = new ValueSignal<>(true);
        SharedValueSignal<Integer> source = new SharedValueSignal<>(1);
        Signal<Integer> cached = Signal
                .cached(() -> enabled.peek() ? source.get() : 0);

        List<Object> seen = new ArrayList<>();
        Span label = new Span();
        Signal.effect(label, () -> {
            try {
                seen.add(cached.get());
            } catch (MissingSignalUsageException e) {
                seen.add("missing signal usage");
            }
        });
        host.add(label);

        // The next computation takes the branch that reads no signal
        enabled.set(false);
        source.set(2);

        // The source gets back the value of the last successful computation
        enabled.set(true);
        source.set(1);

        // Check the effect before reading, because a read computes again
        // and would run the effect also when it does not listen
        List<Object> effectRuns = List.copyOf(seen);
        String peek;
        try {
            peek = String.valueOf(cached.peek());
        } catch (MissingSignalUsageException e) {
            peek = "missing signal usage";
        }
        check(effectRuns.equals(List.of(1, "missing signal usage", 1)),
                "effect runs: expected [1, missing signal usage, 1], got "
                        + effectRuns + " (cached.peek() then: " + peek
                        + ")");
        same("1", peek, "cached.peek() after source.set(1)");
        return "effect runs " + effectRuns + ", cached.peek() = " + peek;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new CaseFailure(message);
        }
    }

    private static void same(Object expected, Object actual, String what) {
        if (!Objects.equals(expected, actual)) {
            throw new CaseFailure(
                    what + ": expected " + expected + ", got " + actual);
        }
    }

    @FunctionalInterface
    private interface Action {
        void run() throws Exception;
    }

    private static <X extends Throwable> X expectThrows(Class<X> type,
            Action action, String what) {
        Object result;
        try {
            action.run();
            result = "no exception";
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return type.cast(t);
            }
            result = t;
        }
        throw new CaseFailure(what + ": expected " + type.getSimpleName()
                + ", got " + result);
    }
}
