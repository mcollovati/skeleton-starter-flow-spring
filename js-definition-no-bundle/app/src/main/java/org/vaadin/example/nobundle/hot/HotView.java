package org.vaadin.example.nobundle.hot;

import java.lang.reflect.Constructor;
import java.util.List;

import org.vaadin.example.nobundle.PageHelp;
import org.vaadin.example.nobundle.Setups;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;
import com.vaadin.flow.component.html.Code;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Hotswap cases of vaadin/flow#28105, driven by scripts/hotswap-cases.sh with
 * the dev loop, or by hand with an IDE hotswap. The script changes the "v1"
 * texts below to "v2" (and H2 to a dynamic import), applies the change, and
 * checks what the page shows.
 * <p>
 * Each row shows the JavaScript that the class declares now, read by
 * reflection when the page opens, so after a hotswap a reload shows the new
 * text, which Run must then put in the box. There is no verdict, because the
 * expected text changes with each edit.
 * <p>
 * Keep each expression on one line: the script edits them with sed.
 */
@Route("hot")
public class HotView extends Div implements PageHelp {

    // H1: JavaScript that can run as a string
    @JsDefinition
    public interface HotStringJs extends JsInvokers {
        @JsExpression("this.textContent = 'H1:v1';")
        void mark();
    }

    // H2: the script changes it to a dynamic import of a ./ path, which only
    // the build resolves
    @JsDefinition
    public interface HotImportJs extends JsInvokers {
        @JsExpression("this.textContent = 'H2:v1';")
        void mark();
    }

    // H4: an @EventData value
    @DomEvent("click")
    public static class HotClickEvent extends ComponentEvent<NativeButton> {
        private final String data;

        public HotClickEvent(NativeButton source, boolean fromClient,
                @EventData("'H4:v1'") String data) {
            super(source, fromClient);
            this.data = data;
        }

        public String getData() {
            return data;
        }
    }

    public HotView() {
        add(new H2("Hotswap of JavaScript definitions (vaadin/flow#28105)"));
        add(new Paragraph("Change a declaration in HotView.java, hotswap it"
                + " (IDE recompile, or vaadin-dev apply --no-restart), reload"
                + " this page and press Run. The help (top left) lists the"
                + " steps and what each must show."));
        Div h1 = target("h1");
        Div h2 = target("h2");
        Div h4 = target("h4");
        NativeButton h4Run = new NativeButton("Run h4");
        h4Run.setId("h4-run");
        ComponentUtil.addListener(h4Run, HotClickEvent.class,
                event -> h4.setText(event.getData()));
        add(row("H1 string-capable function", button("h1",
                () -> h1.getElement().executeJs(HotStringJs.class).mark()),
                h1, expression(HotStringJs.class)));
        add(row("H2 function that may get an import", button("h2",
                () -> h2.getElement().executeJs(HotImportJs.class).mark()),
                h2, expression(HotImportJs.class)));
        add(row("H4 @EventData of a click", h4Run, h4, eventData()));
    }

    private static Div row(String label, NativeButton run, Div target,
            String declared) {
        Span name = new Span(label);
        name.getStyle().set("font-weight", "bold").set("margin-right", "1em");
        target.getStyle().set("display", "inline-block")
                .set("min-width", "12em").set("margin", "0 1em")
                .set("border", "1px solid gray");
        Div line = new Div(name, run, target);
        Div declaration = new Div(new Span("Declared now: "),
                new Code(declared));
        declaration.getStyle().set("margin-left", "1em").set("color", "#444")
                .set("font-size", "90%");
        Div row = new Div(line, declaration);
        row.getStyle().set("margin", "0.6em 0");
        return row;
    }

    private static String expression(Class<?> definition) {
        try {
            return definition.getMethod("mark")
                    .getAnnotation(JsExpression.class).value();
        } catch (NoSuchMethodException e) {
            return "(not found: " + e.getMessage() + ")";
        }
    }

    private static String eventData() {
        for (Constructor<?> constructor : HotClickEvent.class
                .getConstructors()) {
            for (var parameter : constructor.getParameters()) {
                EventData data = parameter.getAnnotation(EventData.class);
                if (data != null) {
                    return data.value();
                }
            }
        }
        return "(not found)";
    }

    private static Div target(String id) {
        Div div = new Div(id + ":not run");
        div.setId(id + "-target");
        return div;
    }

    private static NativeButton button(String id, Runnable action) {
        NativeButton button = new NativeButton("Run " + id,
                event -> action.run());
        button.setId(id + "-run");
        return button;
    }

    @Override
    public Help help() {
        String start = "cd app\nmvn com.vaadin:flow-maven-plugin:VERSION"
                + ":install-dev-cli\n.vaadin/vaadin-dev start --jvm-args"
                + " -Dvaadin.contentSecurityPolicy=";
        return new Help(List.of(
                new CaseGroup("H1",
                        "Change H1:v1 to H1:v2. With CSP off a pure redefine"
                                + " (IDE hotswap, or vaadin-dev apply"
                                + " --no-restart) needs no restart and logs"
                                + " no warning: Run h1 shows H1:v2, sent as a"
                                + " string. A plain vaadin-dev apply does not"
                                + " restart either (it did before"
                                + " vaadin/flow#28105 bcc7cdf512). With strict"
                                + " a plain apply restarts, as the function"
                                + " must come from the bundle."),
                new CaseGroup("H2",
                        "Change the expression to a dynamic import of"
                                + " ./plain-import.js that sets H2 and the"
                                + " imported text. A pure redefine logs a"
                                + " JsDefinitionHotswapper warning and Run h2"
                                + " fails in the browser (the import does not"
                                + " resolve). After a restart the development"
                                + " bundle is rebuilt for HotImportJs and Run"
                                + " h2 shows H2:imported:v2."),
                new CaseGroup("H4",
                        "Change H4:v1 to H4:v2 in @EventData. A pure redefine"
                                + " or a plain vaadin-dev apply is enough, with"
                                + " no restart: Run h4 shows H4:v2."),
                new CaseGroup("H3",
                        "The H1 change with CSP strict. A pure redefine logs a"
                                + " warning that calls find no function and"
                                + " that a restart rebuilds the bundle; Run h1"
                                + " leaves the box as it was and the browser"
                                + " console says No JavaScript in the bundle."
                                + " After a restart it works.")),
                List.of(new SetupOption("hotswap-off",
                        "H1, H2 and H4: start with CSP off, edit, apply,"
                                + " reload, Run",
                        start + "off\n(edit HotView.java)\n.vaadin/vaadin-dev"
                                + " apply --no-restart\n.vaadin/vaadin-dev"
                                + " restart",
                        Setups.devOn("off")),
                        new SetupOption("hotswap-strict",
                                "H3: the same with CSP strict",
                                start + "strict\n(edit HotView.java)\n"
                                        + ".vaadin/vaadin-dev apply"
                                        + " --no-restart",
                                Setups.devOn("strict"))),
                "scripts/hotswap-cases.sh does every step with the dev loop"
                        + " and checks the page with HotswapIT; it puts"
                        + " HotView.java back at the end. With a private"
                        + " Maven repository, read its header for the"
                        + " daemon jar setting.");
    }
}
