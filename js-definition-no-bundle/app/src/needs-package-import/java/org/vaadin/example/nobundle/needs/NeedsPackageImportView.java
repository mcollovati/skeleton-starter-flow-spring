package org.vaadin.example.nobundle.needs;

import org.vaadin.example.nobundle.NeedsHelp;
import org.vaadin.example.nobundle.PageHelp;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Profile needs-package-import: a reached method with a dynamic import() of
 * an npm package name, which only the build resolves. The build keeps such a
 * method on the bundle by itself (vaadin/flow#27889), so a build with
 * vaadin.reuse.production.bundle must fail. lit is a dependency of Flow, so
 * the default build can resolve it.
 */
@Route("needs-package-import")
public class NeedsPackageImportView extends Div implements PageHelp {

    @JsDefinition
    public interface NeedsPackageImportJs extends JsInvokers {

        @JsExpression("const lit = await import('lit'); this.textContent = 'R3:' + typeof lit.html;")
        void mark();
    }

    public NeedsPackageImportView() {
        setId("needs-package-import");
        getElement().executeJs(NeedsPackageImportJs.class).mark();
    }

    @Override
    public Help help() {
        return NeedsHelp.of("needs-package-import", "A method with a dynamic import() of the npm package lit.", "R3:function");
    }
}
