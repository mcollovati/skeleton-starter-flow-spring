package org.vaadin.example.snippetimports;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicInteger;

import org.vaadin.example.Helps;
import org.vaadin.example.PageHelp;
import org.vaadin.example.snippetimports.AppSnippetImports.StatusJs;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.Route;

/**
 * Uses the snippets of {@link OtherRouteSnippetJs}, whose module is only in
 * the chunk of {@code /snippet-other} (vaadin/flow#27853). The interface is
 * looked up by its name, so the build does not see that this route uses it,
 * as when an add-on picks a definition at run time.
 * <p>
 * Opened directly, no chunk has registered {@code app-snippet-other.js}, so
 * the snippets can not get it: M1 fails, M2 sends {@code null} and M3 drops
 * the event. The link opens {@code /snippet-other} through the router, which
 * loads its chunk; back here, the snippets work.
 */
@Route("snippet-missing-module")
public class SnippetMissingModuleView extends Div implements PageHelp {

    @Override
    public PageHelp.Help help() {
        return Helps.SNIPPET_MISSING_MODULE;
    }

    static final String DEFINITION = "org.vaadin.example.snippetimports.OtherRouteSnippetJs";

    public SnippetMissingModuleView() {
        JsSnippets snippets = load();

        // M1: a JsFunction given to a call
        Span m1Box = new Span("waiting");
        m1Box.setId("m1-box");
        Span m1Result = new Span();
        m1Result.setId("m1-result");
        NativeButton m1Run = new NativeButton("Run M1", event -> m1Box
                .getElement().executeJs(StatusJs.class)
                .result((JsFunction) invoke(snippets, "marker", "one"),
                        "ignored")
                .then(String.class, value -> m1Result.setText("value " + value),
                        error -> m1Result.setText("failed: " + error)));
        m1Run.setId("m1-run");

        // M2: event data
        Div m2Box = new Div("M2: click me");
        m2Box.setId("m2-box");
        Span m2Result = new Span();
        m2Result.setId("m2-result");
        @SuppressWarnings("unchecked")
        DomEventData<String> eventMark = (DomEventData<String>) invoke(snippets,
                "eventMark");
        AtomicInteger m2Events = new AtomicInteger();
        m2Box.getElement()
                .addEventListener("click",
                        event -> m2Result.setText("event "
                                + m2Events.incrementAndGet() + ": "
                                + event.getEventData(eventMark)))
                .addEventData(eventMark);

        // M3: filter
        Div m3Box = new Div("M3: click me");
        m3Box.setId("m3-box");
        Span m3Result = new Span("events 0");
        m3Result.setId("m3-result");
        AtomicInteger m3Events = new AtomicInteger();
        m3Box.getElement()
                .addEventListener("click", event -> m3Result
                        .setText("events " + m3Events.incrementAndGet()))
                .setFilterExpression((DomEventFilter) invoke(snippets,
                        "marked"));

        Anchor other = new Anchor("snippet-other",
                "Open /snippet-other, which reaches the snippets");
        other.getElement().setAttribute("router-link", true);
        other.setId("other");

        add(new Div(m1Run, new Span(" "), m1Result, new Span(" "), m1Box),
                new Div(m2Box, m2Result), new Div(m3Box, m3Result),
                new Div(other));
    }

    private JsSnippets load() {
        try {
            return JsSnippets.of(Class
                    .forName(DEFINITION, true, getClass().getClassLoader())
                    .asSubclass(JsSnippets.class));
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object invoke(JsSnippets snippets, String name,
            Object... arguments) {
        try {
            for (Method method : snippets.getClass().getMethods()) {
                if (method.getName().equals(name)
                        && method.getParameterCount() == arguments.length) {
                    return method.invoke(snippets, arguments);
                }
            }
            throw new IllegalStateException("No method " + name);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
