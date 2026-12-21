package org.vaadin.example.stringfallback;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.acme.addon.unbundled.BundledCallerJs;
import com.acme.addon.unbundled.BundledParentJs;
import com.acme.addon.unbundled.BundledTwinJs;

import com.vaadin.flow.component.dependency.Uses;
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
 * {@code UnbundledCases}, loaded by its name. See the README for what each
 * case expects in each CSP mode.
 * <p>
 * Each row has a target ({@code #<id>-target}, focusable for the key cases), a
 * button ({@code #<id>-run}) and a result ({@code #<id>-result}). The first
 * child of a row is its label ({@code #<id>-label}), which S8 passes as an
 * element.
 * <p>
 * The three {@code Bundled*} definitions are named here with {@code @Uses}, so
 * the bundle carries them.
 */
@Route("string-fallback")
@Uses(BundledParentJs.class)
@Uses(BundledTwinJs.class)
@Uses(BundledCallerJs.class)
public class StringFallbackView extends Div {

    static final String CASES = "com.acme.addon.unbundled.UnbundledCases";

    private static final Map<String, String> ROWS = new LinkedHashMap<>();

    static {
        ROWS.put("s1", "S1 @JsExpression with a string argument");
        ROWS.put("s2", "S2 no arguments");
        ROWS.put("s3a", "S3 varargs with values");
        ROWS.put("s3b", "S3 varargs without values");
        ROWS.put("s4", "S4 JavaScriptResult<Integer>");
        ROWS.put("s4b", "S4b JavaScriptResult<record>");
        ROWS.put("s5", "S5 await");
        ROWS.put("s6", "S6 JavaScript throws");
        ROWS.put("s7", "S7 shorthand method (prepend)");
        ROWS.put("s8a", "S8 Element argument");
        ROWS.put("s8b", "S8 null Element argument");
        ROWS.put("s9", "S9 Page.executeJs(Class): this");
        ROWS.put("s10", "S10 trailing line comment");
        ROWS.put("s11", "S11 two calls in one round trip");
        ROWS.put("s12", "S12 sub-interface of a bundled definition");
        ROWS.put("s13", "S13 same JavaScript as a bundled definition");
        // S15 comes from the add-on profile prod-only
        ROWS.put("s15b", "S15b import() with an absolute URL and @vite-ignore");
        ROWS.put("s16", "S16 import() with a ./ path (fails unbundled)");
        ROWS.put("n1", "N1 @JsDefinitionImport");
        ROWS.put("n2", "N2 parent with @JsDefinitionImport");
        ROWS.put("n3", "N3 definition with an execution context method");
        ROWS.put("sn1", "SN1 DomEventFilter snippet (press x)");
        ROWS.put("sn2", "SN2 DomEventData snippet (press a key)");
        ROWS.put("sn3", "SN3 JsFunction snippet to a bundled call");
        ROWS.put("sn4", "SN4 JsFunction snippet to an unbundled call");
        ROWS.put("sn5", "SN5 addJsInitializer(JsFunction)");
        ROWS.put("sn6", "SN6/SN7 @DomEvent filter and @EventData (press u)");
        ROWS.put("sn8", "SN8 snippet in a static field (run twice)");
        ROWS.put("sn9", "SN9 snippet in a static field, class initialized outside a request");
        ROWS.put("sn10a", "SN10 variadic JsFunction snippet with values");
        ROWS.put("sn10b", "SN10 variadic JsFunction snippet without values");
        ROWS.put("sn10c", "SN10c [$0, ...$1].join(separator) with values");
        ROWS.put("sn10d", "SN10c [$0, ...$1].join(separator) without values");
        ROWS.put("sn11", "SN11 this of a JsFunction snippet");
        // SN12 and SN13 come from the add-on profile prod-only too
    }

    public StringFallbackView() {
        add(new H2("Definitions the bundle lacks (vaadin/flow#27884)"));
        Paragraph status = new Paragraph();
        status.setId("status");
        add(status);
        ROWS.forEach((id, label) -> add(row(id, label, status)));
        // Cases of add-on profiles, such as R1 of requires-bundle
        try {
            load().keySet().stream().filter(id -> !ROWS.containsKey(id))
                    .forEach(id -> add(row(id, id.toUpperCase(Locale.ROOT)
                            + " (add-on profile case)", status)));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Div row(String id, String label, Paragraph status) {
        Span name = new Span(label);
        name.setId(id + "-label");
        Div target = new Div("Not run");
        target.setId(id + "-target");
        target.getElement().setAttribute("tabindex", "0");
        target.getStyle().set("display", "inline-block")
                .set("min-width", "12em").set("margin", "0 1em")
                .set("border", "1px solid gray");
        Span result = new Span();
        result.setId(id + "-result");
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
        Div row = new Div(name, target, run, result);
        row.getStyle().set("margin", "0.3em 0");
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
