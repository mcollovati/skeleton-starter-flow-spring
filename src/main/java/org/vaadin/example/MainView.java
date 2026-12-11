package org.vaadin.example;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.local.ValueSignal;

import org.vaadin.example.NestedCachedSignalCases.Group;
import org.vaadin.example.NestedCachedSignalCases.SignalCase;

/**
 * Reproducer for vaadin/flow#26131, fix in vaadin/flow#26523.
 * <p>
 * The top part repeats the issue example by hand. Below it, every case of
 * {@link NestedCachedSignalCases} has a "Run" button and a result.
 */
@Route
@PageTitle("Nested cached signals #26131")
public class MainView extends VerticalLayout {

    private final Map<String, Span> results = new LinkedHashMap<>();
    private final Map<String, Div> hosts = new LinkedHashMap<>();
    private final Span summary = new Span();

    public MainView() {
        add(new H1("Nested Signal.cached (vaadin/flow#26131)"));
        add(new Paragraph(
                "Before the fix, reading a cached signal that depends on another "
                        + "cached signal returns an old value when no effect or "
                        + "binding listens to it."));
        add(createDemo());
        add(createCases());
    }

    private VerticalLayout createDemo() {
        ValueSignal<Integer> source = new ValueSignal<>(1);
        Signal<Integer> inner = Signal.cached(source.map(v -> v * 10));
        Signal<Integer> outer = Signal
                .cached(Signal.computed(() -> inner.get() + 1));

        Span sourceValue = new Span();
        sourceValue.setId("demo-source");
        Signal.effect(sourceValue,
                () -> sourceValue.setText("source = " + source.get()));

        Span peeked = new Span("outer.peek() = (not read yet)");
        peeked.setId("demo-peek");

        Div bindingHost = new Div();
        Span binding = new Span();
        binding.setId("demo-binding");
        Signal.effect(binding,
                () -> binding.setText("binding: outer = " + outer.get()));

        Button increment = new Button("source + 1",
                e -> source.set(source.peek() + 1));
        increment.setId("demo-increment");
        Button peek = new Button("Read outer.peek()", e -> peeked
                .setText("outer.peek() = " + outer.peek() + ", expected "
                        + (source.peek() * 10 + 1)));
        peek.setId("demo-peek-button");
        Button toggle = new Button("Attach binding", e -> {
            if (binding.isAttached()) {
                bindingHost.remove(binding);
                e.getSource().setText("Attach binding");
            } else {
                bindingHost.add(binding);
                e.getSource().setText("Detach binding");
            }
        });
        toggle.setId("demo-toggle-binding");

        VerticalLayout demo = new VerticalLayout(new H2("Issue example"),
                new Paragraph(
                        "inner = cached(source * 10), outer = cached(computed(inner + 1)). "
                                + "Read outer, press \"source + 1\", read outer again: "
                                + "before the fix the second read shows the old value. "
                                + "With the binding attached the value is current."),
                sourceValue, new HorizontalLayout(increment, peek, toggle),
                peeked, bindingHost);
        demo.setPadding(false);
        return demo;
    }

    private VerticalLayout createCases() {
        Button runAll = new Button("Run all cases", e -> runAll());
        runAll.setId("run-all");
        runAll.addThemeVariants(ButtonVariant.PRIMARY);
        summary.setId("summary");

        VerticalLayout cases = new VerticalLayout(new H2("Cases"),
                new HorizontalLayout(runAll, summary));
        cases.setPadding(false);

        Map<Group, java.util.List<SignalCase>> byGroup = NestedCachedSignalCases
                .all().stream()
                .collect(Collectors.groupingBy(SignalCase::group,
                        LinkedHashMap::new, Collectors.toList()));
        for (Group group : Group.values()) {
            cases.add(new H2(groupTitle(group)));
            for (SignalCase signalCase : byGroup.getOrDefault(group,
                    java.util.List.of())) {
                cases.add(createRow(signalCase));
            }
        }
        return cases;
    }

    private Div createRow(SignalCase signalCase) {
        Button run = new Button("Run", e -> run(signalCase));
        run.setId("run-" + signalCase.id());

        Span result = new Span("not run");
        result.setId("result-" + signalCase.id());
        results.put(signalCase.id(), result);

        Div host = new Div();
        host.setId("host-" + signalCase.id());
        hosts.put(signalCase.id(), host);

        Div title = new Div(new Span(signalCase.title()),
                new Span(" [" + signalCase.id() + "]"));
        title.getStyle().set("font-weight", "bold");
        Div expected = new Div("Expected: " + signalCase.expected());

        Div row = new Div(title, expected,
                new HorizontalLayout(run, result), host);
        row.getStyle().set("border-bottom", "1px solid #ccc")
                .set("padding", "0.5em 0").set("width", "100%");
        return row;
    }

    /**
     * Runs one case and shows its result.
     *
     * @return {@code true} if the case passed
     */
    boolean run(SignalCase signalCase) {
        Div host = hosts.get(signalCase.id());
        host.removeAll();
        Span result = results.get(signalCase.id());
        try {
            String seen = signalCase.body().run(host);
            result.setText("PASS: " + seen);
            result.getStyle().set("color", "green");
            return true;
        } catch (Throwable t) {
            result.setText("FAIL: " + describe(t));
            result.getStyle().set("color", "red");
            return false;
        } finally {
            host.removeAll();
        }
    }

    private void runAll() {
        int passed = 0;
        StringBuilder failed = new StringBuilder();
        for (SignalCase signalCase : NestedCachedSignalCases.all()) {
            if (run(signalCase)) {
                passed++;
            } else {
                failed.append(failed.isEmpty() ? "" : ", ")
                        .append(signalCase.id());
            }
        }
        int total = NestedCachedSignalCases.all().size();
        summary.setText(passed + "/" + total + " passed"
                + (failed.isEmpty() ? "" : "; failed: " + failed));
    }

    private static String describe(Throwable t) {
        if (t instanceof NestedCachedSignalCases.CaseFailure) {
            return t.getMessage();
        }
        String text = t.getClass().getName() + ": " + t.getMessage();
        if (t.getSuppressed().length > 0) {
            text += " (suppressed: " + Arrays.toString(t.getSuppressed())
                    + ")";
        }
        return "unexpected " + text;
    }

    private static String groupTitle(Group group) {
        return switch (group) {
        case STALE_READ -> "Stale reads (the bug of #26131)";
        case EFFECT -> "Effects and bindings";
        case COST -> "How often computations run";
        case EXCEPTION -> "Exceptions";
        case STATE -> "Transactions and serialization";
        case REVIEW -> "Open review comments on PR #26523";
        };
    }
}
