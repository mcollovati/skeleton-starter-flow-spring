package org.vaadin.example.stringfallback;

import org.vaadin.example.PageHelp;
import org.vaadin.example.PageHelp.CaseGroup;
import org.vaadin.example.PageHelp.SetupOption;
import org.vaadin.example.Setup;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.acme.addon.unbundled.BundledCallerJs;
import com.acme.addon.unbundled.BundledParentJs;
import com.acme.addon.unbundled.BundledTwinJs;

import com.vaadin.flow.component.dependency.Uses;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.router.Route;


/**
 * Cases of vaadin/flow#27884: calls of JavaScript definitions that the
 * production bundle lacks. The definitions are in the add-on package
 * {@code com.acme.addon.unbundled}, and this view gets to them only through
 * {@code UnbundledCases}, loaded by its name.
 * <p>
 * The header says how the application runs ({@link Setup}). Each row says what
 * Run does, what to expect in this setup ({@link CaseSpec}), and, after Run,
 * whether that happened ({@link VerdictJs}): green "PASS: as expected", red
 * "FAIL: differs". The expectations are those of the design of #27884, as
 * {@code StringFallbackIT} checks them, so older Flow versions show red rows.
 * <p>
 * Each row has a target ({@code #<id>-target}, focusable for the key cases), a
 * button ({@code #<id>-run}), a result ({@code #<id>-result}) and a verdict
 * ({@code #<id>-verdict}). The first child of a row is its label
 * ({@code #<id>-label}), which S8 passes as an element.
 * <p>
 * The three {@code Bundled*} definitions are named here with {@code @Uses}, so
 * the bundle carries them.
 */
@Route("string-fallback")
@Uses(BundledParentJs.class)
@Uses(BundledTwinJs.class)
@Uses(BundledCallerJs.class)
public class StringFallbackView extends Div implements PageHelp {

    static final String CASES = "com.acme.addon.unbundled.UnbundledCases";

    public StringFallbackView() {
        Map<String, BiConsumer<Element, Consumer<String>>> cases;
        try {
            cases = load();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        Setup setup = Setup.current();

        add(new H2("Definitions the bundle lacks (vaadin/flow#27884)"));
        add(setupLine(setup));
        add(new Paragraph("Press Run on a row and compare with Expected. The"
                + " verdict turns green when the box and the result show what"
                + " is expected, and red when they still differ two seconds"
                + " after Run or a key press. Expectations are those of"
                + " vaadin/flow#28104 and later; see the README of"
                + " js-definition-reachability for the results of each Flow"
                + " version."));
        Paragraph status = new Paragraph();
        status.setId("status");
        add(status);

        Set<String> known = CaseSpec.ALL.stream().map(CaseSpec::id)
                .collect(Collectors.toSet());
        for (CaseSpec spec : CaseSpec.ALL) {
            // Cases of profiles exist only when the add-on has them
            if (cases.containsKey(spec.id())) {
                add(row(spec, spec.expected().apply(setup), status));
            }
        }
        cases.keySet().stream().filter(id -> !known.contains(id))
                .forEach(id -> add(row(new CaseSpec(id,
                        id.toUpperCase(Locale.ROOT) + " (add-on profile case)",
                        "see UnbundledCases", 27884, s -> null), null,
                        status)));
    }

    /**
     * Which of the setups of this page runs now. The help of the menu lists
     * all of them.
     */
    private Paragraph setupLine(Setup setup) {
        int index = 0;
        String text = null;
        for (SetupOption option : Scenarios.SETUPS) {
            index++;
            if (option.matches(setup)) {
                text = "Running now: " + option.name() + ", setup " + index
                        + " of " + Scenarios.SETUPS.size()
                        + " for this page.";
                break;
            }
        }
        if (text == null) {
            text = "Running now: none of the " + Scenarios.SETUPS.size()
                    + " setups for this page (" + setup.describe() + ").";
        }
        Paragraph line = new Paragraph(text);
        line.setId("setup");
        line.getStyle().set("font-weight", "bold");
        return line;
    }

    @Override
    public List<CaseGroup> caseGroups() {
        return Scenarios.GROUPS;
    }

    @Override
    public List<SetupOption> setups() {
        return Scenarios.SETUPS;
    }

    @Override
    public String setupsNote() {
        return Scenarios.NOTE;
    }

    private static Div row(CaseSpec spec, Expectation expected,
            Paragraph status) {
        String id = spec.id();
        Span name = new Span(spec.title());
        name.setId(id + "-label");
        name.getStyle().set("font-weight", "bold").set("min-width", "22em")
                .set("display", "inline-block");
        Div target = new Div("Not run");
        target.setId(id + "-target");
        target.getElement().setAttribute("tabindex", "0");
        target.getStyle().set("display", "inline-block")
                .set("min-width", "12em").set("margin", "0 1em")
                .set("border", "1px solid gray");
        Span result = new Span();
        result.setId(id + "-result");
        result.getStyle().set("margin-left", "1em");
        NativeButton run = new NativeButton("Run", event -> {
            Consumer<String> setResult = result::setText;
            try {
                load().get(id).accept(target.getElement(), setResult);
                status.setText("called " + id);
            } catch (RuntimeException | ReflectiveOperationException e) {
                result.setText("failed: " + e);
            }
        });
        run.setId(id + "-run");

        Div details = new Div();
        details.getStyle().set("flex-basis", "100%").set("margin-left", "1em")
                .set("font-size", "smaller");
        Anchor issue = new Anchor(
                "https://github.com/vaadin/flow/issues/" + spec.issue(),
                "vaadin/flow#" + spec.issue());
        issue.setTarget("_blank");
        details.add(new Div(new Span("What: " + spec.what() + " ("), issue,
                new Span(")")));
        Span verdict = new Span();
        verdict.setId(id + "-verdict");
        if (expected == null) {
            details.add(new Div("Expected: see the README"));
        } else {
            details.add(new Div(new Span("Expected: "
                    + expected.description() + " \u2014 "), verdict));
            if (!expected.alsoCheck().isEmpty()) {
                Div also = new Div("Also check: " + expected.alsoCheck());
                also.getStyle().set("font-style", "italic");
                details.add(also);
            }
        }

        Div row = new Div(name, target, run, result, details);
        row.getStyle().set("display", "flex").set("flex-wrap", "wrap")
                .set("align-items", "center").set("padding", "0.4em 0")
                .set("border-bottom", "1px solid #ddd");
        if (expected != null) {
            row.getElement().executeJs(VerdictJs.class).watch(
                    target.getElement(), result.getElement(),
                    run.getElement(), verdict.getElement(),
                    expected.targetPattern(), expected.resultPattern(),
                    expected.keyHint());
        }
        return row;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, BiConsumer<Element, Consumer<String>>> load()
            throws ReflectiveOperationException {
        Class<?> cases = Class.forName(CASES, true,
                StringFallbackView.class.getClassLoader());
        return (Map<String, BiConsumer<Element, Consumer<String>>>) cases
                .getMethod("cases").invoke(null);
    }
}
