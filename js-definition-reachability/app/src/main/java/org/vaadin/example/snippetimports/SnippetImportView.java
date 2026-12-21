package org.vaadin.example.snippetimports;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import com.acme.addon.SnippetImportJs;
import org.vaadin.example.Helps;
import org.vaadin.example.PageHelp;
import org.vaadin.example.snippetimports.AppSnippetImports.AppSnippetJs;
import org.vaadin.example.snippetimports.AppSnippetImports.AttachSnippetJs;
import org.vaadin.example.snippetimports.AppSnippetImports.CounterJs;
import org.vaadin.example.snippetimports.AppSnippetImports.CounterSnippetJs;
import org.vaadin.example.snippetimports.AppSnippetImports.LitSnippetJs;
import org.vaadin.example.snippetimports.AppSnippetImports.MissingExportSnippetJs;
import org.vaadin.example.snippetimports.AppSnippetImports.StatusJs;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.Route;

/**
 * Cases for vaadin/flow#27853: {@code @JsDefinitionImport} on a
 * {@code JsSnippets} interface. Each row has a box, a "Run" button and a
 * result. N1-N9 and N11 must work, N10 fails in the browser on purpose, Y1-Y4
 * must be refused in Java and the result shows the message.
 */
@Route("snippet-imports")
public class SnippetImportView extends Div implements PageHelp {

    @Override
    public PageHelp.Help help() {
        return Helps.SNIPPET_IMPORTS;
    }

    private static final SnippetImportJs ADDON = JsSnippets
            .of(SnippetImportJs.class);

    private final Map<String, Span> results = new HashMap<>();

    public SnippetImportView() {
        add(new H1("Imports in snippets (vaadin/flow#27853)"));

        add(new H3("Add-on snippets SnippetImportJs (modules of the jar)"));
        row("n1", "JsFunction: default and named export, capture, parameter",
                (box, result) -> status(box).apply(ADDON.formatter("one"),
                        "two"));
        row("n2", "JsFunction: namespace, default export through it",
                (box, result) -> status(box).apply(ADDON.labeller(), "two"));

        // N3: event data, sent with each click on the box
        Div n3Box = row("n3", "DomEventData: click the box", null);
        Span n3Result = results.get("n3");
        DomEventData<String> formatted = ADDON.formattedEventType("x");
        n3Box.getElement().addEventListener("click",
                event -> n3Result.setText(
                        "event data " + event.getEventData(formatted)))
                .addEventData(formatted);

        // N4: filter; only clicks with data-mode="on" are sent. Run sets it
        AtomicInteger n4Events = new AtomicInteger();
        Div n4Box = row("n4", "DomEventFilter: Run sets data-mode=on",
                (box, result) -> box.getElement().setAttribute("data-mode",
                        "on"));
        n4Box.getElement().setAttribute("data-mode", "off");
        Span n4Result = results.get("n4");
        n4Result.setText("events 0");
        n4Box.getElement()
                .addEventListener("click", event -> n4Result
                        .setText("events " + n4Events.incrementAndGet()))
                .setFilterExpression(ADDON.modeIs("[on]"));

        row("n5", "this and arguments of the caller", (box,
                result) -> status(box).applyWithThis(ADDON.describeCall(),
                        "five"));
        row("n6", "local const with the name of an import",
                (box, result) -> status(box).apply(ADDON.localShadow("six"),
                        "ignored"));

        add(new H3("Application snippets"));
        row("n7", "AppSnippetJs extends SnippetImportJs, own import of format",
                (box, result) -> {
                    AppSnippetJs app = JsSnippets.of(AppSnippetJs.class);
                    status(box).apply(app.appFormat("seven"), "ignored");
                    show(status(box).result(app.formatter("seven"), "x"),
                            result);
                });
        row("n8", "npm package (lit)", (box, result) -> status(box)
                .render(JsSnippets.of(LitSnippetJs.class).renderer("eight")));
        row("n9", "invoker and snippet import the same module",
                (box, result) -> {
                    CounterJs counter = box.getElement()
                            .executeJs(CounterJs.class);
                    counter.increment();
                    counter.increment();
                    status(box).apply(
                            JsSnippets.of(CounterSnippetJs.class).reader(),
                            "ignored");
                });
        row("n10", "export the module does not have: fails in the browser",
                (box, result) -> show(status(box).result(
                        JsSnippets.of(MissingExportSnippetJs.class)
                                .call("ten"),
                        "ignored"), result));

        // N11: in the response that shows the view
        Div n11Box = row("n11", "used when the view is attached",
                (box, result) -> status(box).apply(JsSnippets
                        .of(AttachSnippetJs.class).shouter("again"), "now"));
        n11Box.addAttachListener(event -> status(n11Box).apply(
                JsSnippets.of(AttachSnippetJs.class).shouter("attach"),
                "now"));

        add(new H3("Refused in Java"));
        row("y1", "a parameter with the name of an import",
                (box, result) -> JsSnippets
                        .of(AppSnippetImports.ParameterHidesImportJs.class)
                        .echo());
        row("y2", "event data with an import named element",
                (box, result) -> JsSnippets.of(
                        AppSnippetImports.EventParameterHidesImportJs.class)
                        .shouted());
        row("y3", "import that names nothing", (box, result) -> JsSnippets
                .of(AppSnippetImports.NoNamesSnippetJs.class).one());
        row("y4", "import on an interface that declares no method",
                (box, result) -> JsSnippets
                        .of(AppSnippetImports.ImportOnEmptySnippetJs.class)
                        .shouted());
    }

    private static StatusJs status(Div box) {
        return box.getElement().executeJs(StatusJs.class);
    }

    private static void show(PendingJavaScriptResult pending, Span result) {
        pending.then(String.class, value -> result.setText("value " + value),
                error -> result.setText("failed: " + error));
    }

    private Div row(String id, String title,
            SerializableConsumer2<Div, Span> action) {
        Div box = new Div("Box " + id);
        box.setId(id + "-box");
        box.getStyle().set("border", "1px solid gray").set("padding", "4px");
        Span result = new Span();
        result.setId(id + "-result");
        results.put(id, result);
        NativeButton run = new NativeButton("Run", event -> {
            if (action == null) {
                return;
            }
            try {
                action.accept(box, result);
                if (result.getText().isEmpty()) {
                    result.setText("called");
                }
            } catch (RuntimeException e) {
                result.setText("refused: " + e.getClass().getSimpleName()
                        + ": " + e.getMessage());
            }
        });
        run.setId(id + "-run");
        Div row = new Div(new Span(id.toUpperCase() + " " + title + " "), run,
                new Span(" "), result, box);
        row.getStyle().set("margin-bottom", "12px");
        add(row);
        return box;
    }

    @FunctionalInterface
    interface SerializableConsumer2<A, B> extends java.io.Serializable {
        void accept(A a, B b);
    }
}
