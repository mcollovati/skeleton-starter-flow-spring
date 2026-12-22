package org.vaadin.example.nobundle.needs;

import org.vaadin.example.nobundle.NeedsHelp;
import org.vaadin.example.nobundle.PageHelp;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Profile needs-relative-import: a reached method with a dynamic import() of
 * a ./ path, which only the build resolves. The build keeps such a method on
 * the bundle by itself (vaadin/flow#27889), so a build with
 * vaadin.reuse.production.bundle must fail.
 */
@Route("needs-relative-import")
public class NeedsRelativeImportView extends Div implements PageHelp {

    @JsDefinition
    public interface NeedsRelativeImportJs extends JsInvokers {

        @JsExpression("const module = await import('./plain-import.js'); this.textContent = module.plainImported('R2');")
        void mark();
    }

    public NeedsRelativeImportView() {
        setId("needs-relative-import");
        getElement().executeJs(NeedsRelativeImportJs.class).mark();
    }

    @Override
    public Help help() {
        return NeedsHelp.of("needs-relative-import", "A method with a dynamic import() of the ./ path ./plain-import.js.", "imported:R2");
    }
}
