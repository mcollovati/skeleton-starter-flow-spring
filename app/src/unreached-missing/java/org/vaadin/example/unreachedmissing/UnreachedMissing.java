package org.vaadin.example.unreachedmissing;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * U8: a definition that imports a file that does not exist, and that no route
 * uses. A production build does not render it, so it must not stop the
 * build. A development build renders every definition, so it stops there
 * (vaadin/flow#27568), as a missing {@code @JsModule} file of an unused class
 * does.
 */
public final class UnreachedMissing {

    private UnreachedMissing() {
    }

    @JsDefinition
    @JsDefinitionImport(from = "./acme-unreached-missing.js", defaultExport = "missing")
    public interface UnreachedMissingJs extends JsInvokers {

        @JsExpression("return missing($0);")
        PendingJavaScriptResult call(String text);
    }
}
