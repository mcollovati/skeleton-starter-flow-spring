package org.vaadin.example.unreachedmissing;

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
 * The cases of vaadin/flow#27424 that must still build and work after
 * vaadin/flow#27568, which stops the build on a missing {@code ./} module.
 * Added by the {@code unreached-missing} profile; {@code UnreachedMissingIT}
 * checks them.
 * <ul>
 * <li>U0: a definition with a resolved import.
 * <li>U6: an npm package that the project does not declare, but that is
 * installed as a dependency of {@code lit}. The build keeps the function and
 * says so only at DEBUG level.
 * <li>U8: {@link UnreachedMissing.UnreachedMissingJs} imports a file that does
 * not exist. This view does not use it, so a production build must pass.
 * </ul>
 */
@Route("unreached-missing")
public class UnreachedMissingView extends Div {

    /** U0: resolved. */
    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js", defaultExport = "format")
    public interface ResolvedJs extends JsInvokers {

        @JsExpression("this.textContent = format($0);")
        void show(String text);
    }

    /** U6: an installed npm package that the project does not declare. */
    @JsDefinition
    @JsDefinitionImport(from = "@lit/reactive-element", exports = "ReactiveElement")
    public interface UndeclaredPackageJs extends JsInvokers {

        @JsExpression("return typeof ReactiveElement;")
        PendingJavaScriptResult type();
    }

    public UnreachedMissingView() {
        Div box = new Div("box u0");
        box.setId("u0-box");
        NativeButton u0 = new NativeButton("Run u0", event -> box.getElement()
                .executeJs(ResolvedJs.class).show("zero"));
        u0.setId("u0-run");
        add(new Div(u0, box));

        Span result = new Span();
        result.setId("u6-result");
        NativeButton u6 = new NativeButton("Run u6",
                event -> getElement().executeJs(UndeclaredPackageJs.class)
                        .type()
                        .then(String.class,
                                value -> result.setText("value " + value),
                                error -> result
                                        .setText("browser error: " + error)));
        u6.setId("u6-run");
        add(new Div(u6, result));
    }
}
