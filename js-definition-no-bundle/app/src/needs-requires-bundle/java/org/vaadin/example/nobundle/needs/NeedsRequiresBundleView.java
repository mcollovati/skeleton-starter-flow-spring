package org.vaadin.example.nobundle.needs;

import org.vaadin.example.nobundle.NeedsHelp;
import org.vaadin.example.nobundle.PageHelp;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Profile needs-requires-bundle: a reached method marked with
 * requiresBundle, for JavaScript that must be transpiled
 * (vaadin/flow#27889). A build with vaadin.reuse.production.bundle must fail.
 */
@Route("needs-requires-bundle")
public class NeedsRequiresBundleView extends Div implements PageHelp {

    @JsDefinition
    public interface NeedsRequiresBundleJs extends JsInvokers {

        @JsExpression(value = "this.textContent = 'R1';", requiresBundle = true)
        void mark();
    }

    public NeedsRequiresBundleView() {
        setId("needs-requires-bundle");
        getElement().executeJs(NeedsRequiresBundleJs.class).mark();
    }

    @Override
    public Help help() {
        return NeedsHelp.of("needs-requires-bundle", "A method marked with requiresBundle, an attribute that only the prototype vaadin/flow#27889 has; this page does not compile with #28105.", "R1");
    }
}
