package org.vaadin.example.nobundle.fallback;

import java.util.List;

import org.vaadin.example.nobundle.Expectation;
import org.vaadin.example.nobundle.PageHelp;
import org.vaadin.example.nobundle.Setup;
import org.vaadin.example.nobundle.Setups;
import org.vaadin.example.nobundle.VerdictJs;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsStringFallback;
import com.vaadin.flow.router.Route;

/**
 * Profile string-fallback (vaadin/flow#28105): code that sends JavaScript as
 * a string, as an add-on the application can not change does, and the
 * {@link JsStringFallback} interface the application adds for it. With the CSP
 * mode warn or strict, the server sends the id of the fallback function, so a
 * development bundle that lacks it must be rebuilt.
 * <p>
 * The call runs when the page opens and again on Run ({@code #fb1-run}); the
 * box is {@code #fb1-target}, as StringFallbackIT expects.
 */
@Route("string-fallback")
public class StringFallbackView extends Div implements PageHelp {

    private static final String SCRIPT = "this.textContent = 'FB1:' + $0";

    @JsDefinition
    @JsStringFallback
    public interface FallbackJs extends JsInvokers {
        @JsExpression(SCRIPT)
        PendingJavaScriptResult mark(String text);
    }

    public StringFallbackView() {
        Setup setup = Setup.current();
        add(new H2("@JsStringFallback for JavaScript sent as a string"
                + " (vaadin/flow#28105)"));
        add(new Paragraph(setup.describe()));

        Div target = new Div("FB1:waiting");
        target.setId("fb1-target");
        target.getStyle().set("display", "inline-block")
                .set("min-width", "12em").set("margin", "0 1em")
                .set("border", "1px solid gray");
        Span result = new Span();
        result.setId("fb1-result");
        NativeButton run = new NativeButton("Run", event -> {
            target.setText("FB1:waiting");
            target.getElement().executeJs(SCRIPT, "ok");
        });
        run.setId("fb1-run");
        Span verdict = new Span();
        verdict.setId("fb1-verdict");
        verdict.getStyle().set("margin-left", "1em");
        Span label = new Span("FB1 executeJs with a string");
        label.getStyle().set("font-weight", "bold");

        Expectation expected = Expectation.box("FB1:ok");
        Div details = new Div(
                new Div("Run: getElement().executeJs with the JavaScript of"
                        + " FallbackJs as a string, as when the page opened"),
                new Div("Expected: " + expected.description()),
                new Div("JavaScript: " + (setup.off()
                        ? "CSP off: sent as the string"
                        : "CSP " + setup.csp() + ": the server sends the id"
                                + " of the FallbackJs function, which the"
                                + " bundle must have")));
        details.getStyle().set("margin-left", "1em").set("color", "#444")
                .set("font-size", "90%");
        Div row = new Div(new Div(label, target, run, result, verdict),
                details);
        add(row);
        target.getElement().executeJs(SCRIPT, "ok");
        row.getElement().executeJs(VerdictJs.class).watch(target.getElement(),
                result.getElement(), run.getElement(), verdict.getElement(),
                expected.targetPattern(), expected.resultPattern(),
                expected.keyHint());
    }

    @Override
    public Help help() {
        String seed = Setups.devCommands("", "strict", false)
                + "\n(wait for the page, stop the application; this keeps a"
                + " bundle without FallbackJs in app/src/main/bundles)\n";
        return new Help(List.of(new CaseGroup("FB1",
                "executeJs with a string, whose text a @JsStringFallback"
                        + " definition declares. The page must show FB1:ok"
                        + " in every setup. To check the dev bundle check,"
                        + " start from a project bundle that lacks FallbackJs:"
                        + " with CSP off it is kept and FallbackJs is listed"
                        + " as sent as a string; with warn or strict the"
                        + " startup log names FallbackJs in the list of"
                        + " JavaScript the bundle does not carry, and the"
                        + " bundle is rebuilt.")),
                List.of(new SetupOption("bundled-fallback-off",
                        "Kept bundle, no rebuild, FB1:ok from the string",
                        seed + Setups.devCommands("string-fallback", "off",
                                true),
                        Setups.devOn("off")),
                        new SetupOption("bundled-fallback-warn",
                                "Rebuilt for FallbackJs, FB1:ok from the"
                                        + " bundle",
                                seed + Setups.devCommands("string-fallback",
                                        "warn", true),
                                Setups.devOn("warn")),
                        new SetupOption("bundled-fallback-strict",
                                "The same with strict",
                                seed + Setups.devCommands("string-fallback",
                                        "strict", true),
                                Setups.devOn("strict"))),
                "scripts/no-bundle-cases.sh bundled-fallback-off"
                        + " bundled-fallback-warn bundled-fallback-strict"
                        + " runs them with StringFallbackIT.");
    }
}
