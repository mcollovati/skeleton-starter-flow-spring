package org.vaadin.example.nobundle;

import java.util.function.Consumer;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;

/**
 * A row of a case whose Run changes the text of a box: a label, the box
 * ({@code <id>-target}), Run ({@code <id>-run}), a result
 * ({@code <id>-result}), a verdict ({@code <id>-verdict}, see
 * {@link VerdictJs}), and below them what Run does, what to expect and how the
 * JavaScript gets to the browser.
 */
public final class CaseRow {

    private CaseRow() {
    }

    /**
     * @param id
     *            the id prefix, such as rb1
     * @param label
     *            the label
     * @param does
     *            what Run does
     * @param expected
     *            what Run must show in this setup
     * @param arrival
     *            how the JavaScript gets to the browser in this setup
     * @param run
     *            what Run calls, with the box
     */
    public static Div of(String id, String label, String does,
            Expectation expected, String arrival, Consumer<Div> run) {
        Div box = new Div("Not run");
        box.setId(id + "-target");
        box.getStyle().set("display", "inline-block").set("min-width", "12em")
                .set("margin", "0 1em").set("border", "1px solid gray");
        Span result = new Span();
        result.setId(id + "-result");
        NativeButton button = new NativeButton("Run", event -> {
            try {
                run.accept(box);
            } catch (RuntimeException e) {
                result.setText("failed: " + e);
            }
        });
        button.setId(id + "-run");
        Span verdict = new Span();
        verdict.setId(id + "-verdict");
        verdict.getStyle().set("margin-left", "1em");
        Span name = new Span(label);
        name.setId(id + "-label");
        name.getStyle().set("font-weight", "bold");
        Div details = new Div(new Div("Run: " + does),
                new Div("Expected: " + expected.description()),
                new Div("JavaScript: " + arrival));
        if (!expected.alsoCheck().isEmpty()) {
            details.add(new Div("Also check: " + expected.alsoCheck()));
        }
        details.getStyle().set("margin-left", "1em").set("color", "#444")
                .set("font-size", "90%");
        Div row = new Div(new Div(name, box, button, result, verdict),
                details);
        row.getStyle().set("margin", "0.6em 0");
        row.getElement().executeJs(VerdictJs.class).watch(box.getElement(),
                result.getElement(), button.getElement(), verdict.getElement(),
                expected.targetPattern(), expected.resultPattern(),
                expected.keyHint());
        return row;
    }
}
