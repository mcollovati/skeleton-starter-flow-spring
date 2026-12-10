package org.vaadin.example.missingpackage;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * A reached definition that imports an npm package that the project does not
 * declare and that is not installed (vaadin/flow#27424). The build keeps the
 * function, as the package could be installed as a dependency of another
 * one, and says so only at DEBUG level. So Vite stops the build. Added by the
 * {@code missing-package} profile only.
 */
@Route("missing-package")
public class MissingPackageView extends Div {

    @JsDefinition
    @JsDefinitionImport(from = "acme-not-installed-package", exports = "run")
    public interface MissingPackageJs extends JsInvokers {

        @JsExpression("return run($0);")
        PendingJavaScriptResult call(String text);
    }

    public MissingPackageView() {
        Span result = new Span();
        result.setId("result");
        NativeButton run = new NativeButton("Run",
                event -> getElement().executeJs(MissingPackageJs.class)
                        .call("x")
                        .then(String.class,
                                value -> result.setText("value " + value),
                                error -> result.setText("failed: " + error)));
        run.setId("run");
        add(run, result);
    }
}
