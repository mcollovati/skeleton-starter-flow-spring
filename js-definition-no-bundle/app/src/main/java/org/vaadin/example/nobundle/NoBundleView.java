package org.vaadin.example.nobundle;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.acme.plain.PlainBox;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;

/**
 * One row per case P1-P8: the add-on's calls and snippets, whose JavaScript
 * needs no bundle (vaadin/flow#27884, #28105).
 * <p>
 * Each row has a label, a PlainBox target ({@code <id>-target}), a Run button
 * ({@code <id>-run}), a result ({@code <id>-result}) and a verdict
 * ({@code <id>-verdict}, see {@link VerdictJs}), and below them what Run
 * does, what to expect, and how the JavaScript gets to the browser in the
 * current {@link Setup}. The expected texts are those NoBundleIT checks; they
 * are the same in every setup, only the way the JavaScript arrives differs.
 */
@Route("")
public class NoBundleView extends Div implements PageHelp {

    private record Case(String id, String label, String does,
            Expectation expected, BiConsumer<PlainBox, Consumer<String>> run) {
    }

    private static final List<Case> CASES = List.of(
            new Case("p1", "P1 element call",
                    "PlainJs.mark: an element call that sets the text",
                    Expectation.box("P1:marked"),
                    (box, result) -> box.mark("marked")),
            new Case("p2", "P2 element call with a result",
                    "PlainJs.twice(21): an element call that returns a value",
                    Expectation.result("P2:42"),
                    (box, result) -> box.twice(21, result)),
            new Case("p3", "P3 page call: this",
                    "PlainPageJs.markThis: a page call that shows what this is;"
                            + " strict code, so null as a string and from the"
                            + " bundle",
                    Expectation.box("P3:null"),
                    (box, result) -> box.markThis()),
            new Case("p4", "P4 filter snippet",
                    "a keydown listener with the filter snippet"
                            + " PlainSnippets.isKey(x): other keys are"
                            + " filtered out",
                    Expectation.result("P4:keydown").afterKeys("x"),
                    (box, result) -> box.listenForKey("x", result)),
            new Case("p5", "P5 event data snippet",
                    "a keydown listener with the event data snippet"
                            + " PlainSnippets.keyWith",
                    Expectation.resultLike("«P5:<key>:data»", "^P5:.+:data$")
                            .afterKeys("any key"),
                    (box, result) -> box.listenWithData(result)),
            new Case("p6", "P6 initializer snippet",
                    "addJsInitializer with PlainSnippets.initializer",
                    Expectation.box("P6:initialized"),
                    (box, result) -> box.initialize()),
            new Case("p7", "P7 @DomEvent filter and @EventData",
                    "a component listener for PlainKeyEvent, whose @DomEvent"
                            + " filter lets only u through; the expressions"
                            + " are always sent, as listener settings",
                    Expectation.result("P7:u").afterKeys("u"),
                    (box, result) -> box.listenForU(result)),
            new Case("p8", "P8 snippet passed to a call",
                    "PlainJs.callWith with the snippet PlainSnippets.marker",
                    Expectation.box("P8:snippet:call"),
                    (box, result) -> box.callWithMarker()));

    public NoBundleView() {
        Setup setup = Setup.current();
        add(new H2("JS definitions without a bundle build"
                + " (vaadin/flow#27884, #28105)"));
        Paragraph how = new Paragraph(setup.describe());
        how.setId("setup");
        add(how);
        add(new Paragraph("Press Run on a row and compare with Expected. The"
                + " verdict turns green when the box and the result show what"
                + " is expected, and red when they still differ two seconds"
                + " after Run or a key press. The help (top left) lists the"
                + " setups and how to start each."));
        Paragraph status = new Paragraph();
        status.setId("status");
        add(status);
        for (Case c : CASES) {
            add(row(c, setup, status));
        }
    }

    private static Div row(Case c, Setup setup, Paragraph status) {
        String id = c.id();
        PlainBox box = new PlainBox();
        box.setId(id + "-target");
        box.getStyle().set("display", "inline-block").set("min-width", "12em")
                .set("margin", "0 1em").set("border", "1px solid gray");
        Span result = new Span();
        result.setId(id + "-result");
        NativeButton run = new NativeButton("Run", event -> {
            try {
                c.run().accept(box, result::setText);
                status.setText("called " + id);
            } catch (RuntimeException e) {
                result.setText("failed: " + e);
            }
        });
        run.setId(id + "-run");
        Span verdict = new Span();
        verdict.setId(id + "-verdict");
        verdict.getStyle().set("margin-left", "1em");
        Span label = new Span(c.label());
        label.setId(id + "-label");
        label.getStyle().set("font-weight", "bold");
        Div line = new Div(label, box, run, result, verdict);

        Expectation expected = c.expected();
        Div details = new Div();
        details.getStyle().set("margin-left", "1em").set("color", "#444")
                .set("font-size", "90%");
        details.add(new Div("Run: " + c.does()));
        details.add(new Div("Expected: " + expected.description()));
        details.add(new Div("JavaScript: " + arrival(id, setup)));

        Div row = new Div(line, details);
        row.getStyle().set("margin", "0.6em 0");
        row.getElement().executeJs(VerdictJs.class).watch(box.getElement(),
                result.getElement(), run.getElement(), verdict.getElement(),
                expected.targetPattern(), expected.resultPattern(),
                expected.keyHint());
        return row;
    }

    /** How the JavaScript of a case gets to the browser in this setup. */
    private static String arrival(String id, Setup setup) {
        if ("p7".equals(id)) {
            return "the filter and the event data expressions are listener"
                    + " settings and always sent; with a bundle the browser"
                    + " runs the bundled function for them";
        }
        String marker = "the marker comment " + id.toUpperCase()
                + " followed by a dash and js";
        if (setup.strings()) {
            return "sent as a string; in the developer tools the UIDL"
                    + " response has " + marker;
        }
        if (setup.hotdeploy()) {
            return "from the frontend development server; the UIDL has no "
                    + "JavaScript text";
        }
        return "from the bundle; the UIDL has no JavaScript text (no "
                + marker + ")";
    }

    @Override
    public Help help() {
        return new Help(List.of(
                new CaseGroup("P1-P8",
                        "The calls and snippets of the add-on plain-addon,"
                                + " which has no @JsModule, no npm package and"
                                + " no import. Each works in every setup. With"
                                + " CSP off and no project bundle, development"
                                + " mode builds no bundle for them and sends"
                                + " them as strings (vaadin/flow#28105); with"
                                + " warn or strict it builds a development"
                                + " bundle. Production mode always builds a"
                                + " bundle with them."),
                new CaseGroup("Startup log",
                        "Development mode logs which definitions the bundle"
                                + " lacks: one line for those sent as strings,"
                                + " one for those it rebuilds the bundle for,"
                                + " and whether a development mode bundle build"
                                + " is needed.")),
                Setups.mainRuns(),
                "scripts/no-bundle-cases.sh runs them all with NoBundleIT.");
    }
}
