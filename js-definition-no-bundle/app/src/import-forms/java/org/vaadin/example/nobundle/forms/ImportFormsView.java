package org.vaadin.example.nobundle.forms;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.vaadin.example.nobundle.PageHelp;
import org.vaadin.example.nobundle.Setup;
import org.vaadin.example.nobundle.Setups;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;
import com.vaadin.flow.component.html.Code;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Profile import-forms (vaadin/flow#28105): one definition per form of
 * JavaScript, so the startup log of the dev bundle check names each one in the
 * list it belongs to.
 * <p>
 * Fn: needs the bundle, so a dev bundle that lacks it is rebuilt
 * ("Detected JavaScript that the bundle does not carry, declared by: ...").
 * Sn: runs as a string with the CSP mode off ("The bundle does not carry
 * JavaScript declared by ..., which is sent to the browser as a string").
 * <p>
 * Nothing here is called: development mode checks every definition. Every
 * import must still build, as the bundle is rebuilt for the Fn ones.
 */
@Route("import-forms")
public class ImportFormsView extends Div implements PageHelp {

    // F1: a ./ path, which only the build resolves
    @JsDefinition
    public interface F1RelativeImportJs extends JsInvokers {
        @JsExpression("const m = await import('./plain-import.js'); this.textContent = m.plainImported('F1');")
        void run();
    }

    // F2: an npm package
    @JsDefinition
    public interface F2PackageImportJs extends JsInvokers {
        @JsExpression("const m = await import('lit'); this.textContent = 'F2:' + typeof m.html;")
        void run();
    }

    // F3: a computed path
    @JsDefinition
    public interface F3ComputedImportJs extends JsInvokers {
        @JsExpression("const m = await import(/* @vite-ignore */ $0); this.textContent = 'F3:' + typeof m;")
        void run(String path);
    }

    // F4: a quote in a regular expression literal hides the import from the
    // blanking of strings
    @JsDefinition
    public interface F4RegexHiddenImportJs extends JsInvokers {
        @JsExpression("const s = $0.replace(/'/g, ''); const m = await import('lit'); this.textContent = 'F4:' + s + typeof m.html;")
        void run(String text);
    }

    // F5: import.meta, which a string compiled as a function can not use
    @JsDefinition
    public interface F5ImportMetaJs extends JsInvokers {
        @JsExpression("this.textContent = 'F5:' + typeof import.meta.url;")
        void run();
    }

    // F6: an import only in a comment, which errs on the side of the bundle
    @JsDefinition
    public interface F6CommentImportJs extends JsInvokers {
        @JsExpression("this.textContent = 'F6'; // not import('lit')")
        void run();
    }

    // F7: one method runs as a string, the other needs the bundle, so the
    // definition is in the "does not carry" list
    @JsDefinition
    public interface F7MixedJs extends JsInvokers {
        @JsExpression("this.textContent = 'F7a';")
        void plain();

        @JsExpression("const m = await import('lit'); this.textContent = 'F7b:' + typeof m.html;")
        void imports();
    }

    // F8: event data with an npm import (the log names the event type)
    @DomEvent("f8-event")
    public static class F8Event extends ComponentEvent<ImportFormsView> {
        public F8Event(ImportFormsView source, boolean fromClient,
                @EventData("(import('lit'), event.type + '-F8')") String type) {
            super(source, fromClient);
        }
    }

    // S1: an absolute path
    @JsDefinition
    public interface S1AbsoluteImportJs extends JsInvokers {
        @JsExpression("const m = await import(/* @vite-ignore */ '/VAADIN/s1.js'); this.textContent = 'S1:' + typeof m;")
        void run();
    }

    // S2: an https URL
    @JsDefinition
    public interface S2HttpsImportJs extends JsInvokers {
        @JsExpression("const m = await import(/* @vite-ignore */ 'https://example.com/s2.js'); this.textContent = 'S2:' + typeof m;")
        void run();
    }

    // S3: a data URL
    @JsDefinition
    public interface S3DataImportJs extends JsInvokers {
        @JsExpression("const m = await import(/* @vite-ignore */ 'data:text/javascript,export default 3'); this.textContent = 'S3:' + m.default;")
        void run();
    }

    // S4: a protocol-relative URL
    @JsDefinition
    public interface S4CdnImportJs extends JsInvokers {
        @JsExpression("const m = await import(/* @vite-ignore */ '//cdn.example.com/s4.js'); this.textContent = 'S4:' + typeof m;")
        void run();
    }

    // S5: no import, but a member called import and a name ending in import
    @JsDefinition
    public interface S5LookAlikeJs extends JsInvokers {
        @JsExpression("const myimport = { meta: 5 }; this.textContent = 'S5:' + myimport.meta;")
        void run();
    }

    public ImportFormsView() {
        setId("import-forms");
        addListener(F8Event.class, event -> status.setText("F8 event"));
        add(new H2("import() forms in the dev bundle check"
                + " (vaadin/flow#28105)"));
        add(new Paragraph(Setup.current().describe()));
        add(new Paragraph("Nothing here runs: the result is in the startup"
                + " log of development mode. Each definition below must be in"
                + " the list its Expected column names. The help (top left)"
                + " quotes both log lines."));
        status.setId("import-forms-status");
        status.setText("Import forms: see the startup log");
        add(status);
        Div table = new Div();
        Class<?>[] types = ImportFormsView.class.getDeclaredClasses();
        Arrays.sort(types, Comparator.comparing(Class::getSimpleName));
        for (Class<?> type : types) {
            table.add(formRow(type));
        }
        add(table);
    }

    private final Paragraph status = new Paragraph();

    private static Div formRow(Class<?> type) {
        String name = type.getSimpleName();
        String expected = name.startsWith("F7")
                ? "both lists: one method needs the bundle, one runs as a"
                        + " string"
                : name.startsWith("F") ? "does not carry: the bundle is rebuilt"
                        : "sent as a string (with CSP off)";
        Span label = new Span(name);
        label.getStyle().set("font-weight", "bold");
        Div row = new Div(label, new Div("Expected: " + expected));
        for (Method method : type.getDeclaredMethods()) {
            JsExpression expression = method.getAnnotation(JsExpression.class);
            if (expression != null) {
                row.add(new Div(new Code(expression.value())));
            }
        }
        for (Constructor<?> constructor : type.getConstructors()) {
            for (Parameter parameter : constructor.getParameters()) {
                EventData data = parameter.getAnnotation(EventData.class);
                if (data != null) {
                    row.add(new Div(new Code("@EventData " + data.value())));
                }
            }
        }
        row.getStyle().set("margin", "0.5em 0").set("font-size", "90%");
        return row;
    }

    @Override
    public Help help() {
        return new Help(List.of(
                new CaseGroup("F1-F8",
                        "JavaScript that only the build can run: an import()"
                                + " of a ./ path or of a package, a computed"
                                + " path, an import after a quote in a"
                                + " regular expression, import.meta, an import"
                                + " only in a comment (the check errs on the"
                                + " side of the bundle), a definition with one"
                                + " such method (F7), and @EventData with an"
                                + " import (F8, named by its event type"
                                + " ImportFormsView$F8Event). The startup log"
                                + " names them after: Detected JavaScript that"
                                + " the bundle does not carry, declared by."),
                new CaseGroup("S1-S5",
                        "import() forms that the browser can load from a"
                                + " string: an absolute path, https, data and"
                                + " // URLs, and look-alikes such as"
                                + " myimport.meta. The startup log names them,"
                                + " with F7 and the add-on's P1-P8, after: The"
                                + " bundle does not carry JavaScript declared"
                                + " by ..., which is sent to the browser as a"
                                + " string."),
                new CaseGroup("Result",
                        "As F1-F8 need the bundle, the development bundle is"
                                + " always rebuilt in this profile, also with"
                                + " CSP off, and after the rebuild nothing is"
                                + " sent as a string. Both lines are logged"
                                + " before the rebuild.")),
                List.of(new SetupOption("bundled-import-forms",
                        "CSP off: both startup lines, then a rebuild",
                        Setups.devCommands("import-forms", "off", false),
                        Setups.devOn("off"))),
                "scripts/no-bundle-cases.sh bundled-import-forms checks both"
                        + " lines.");
    }
}
