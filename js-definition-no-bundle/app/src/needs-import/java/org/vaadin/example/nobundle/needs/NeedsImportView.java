package org.vaadin.example.nobundle.needs;

import org.vaadin.example.nobundle.NeedsHelp;
import org.vaadin.example.nobundle.PageHelp;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Profile needs-import: a reached definition with @JsDefinitionImport. Only
 * the build can resolve the module, so the application needs a bundle, and a
 * build with vaadin.reuse.production.bundle must fail.
 */
@Route("needs-import")
public class NeedsImportView extends Div implements PageHelp {

    @JsDefinition
    @JsDefinitionImport(from = "./plain-import.js", exports = "plainImported")
    public interface NeedsImportJs extends JsInvokers {

        @JsExpression("this.textContent = plainImported('N1');")
        void mark();
    }

    public NeedsImportView() {
        setId("needs-import");
        getElement().executeJs(NeedsImportJs.class).mark();
    }

    @Override
    public Help help() {
        return NeedsHelp.of("needs-import", "A definition with @JsDefinitionImport of ./plain-import.js.", "imported:N1");
    }
}
