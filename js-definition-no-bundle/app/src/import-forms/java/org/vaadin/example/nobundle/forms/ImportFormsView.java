package org.vaadin.example.nobundle.forms;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;
import com.vaadin.flow.component.html.Div;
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
public class ImportFormsView extends Div {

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
        setText("Import forms: see the startup log");
        addListener(F8Event.class, event -> setText("F8 event"));
    }
}
