package org.vaadin.example.snippetmissingfile;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.Route;

/**
 * A reached snippet that imports a {@code ./} file that does not exist
 * (vaadin/flow#27853). Added by the {@code snippet-missing-file} profile only.
 * The build must stop before Vite, with an error that names
 * {@code MissingFileSnippetJs}, as for a call (vaadin/flow#27568).
 */
@Route("snippet-missing-file")
public class SnippetMissingFileView extends Div {

    @JsDefinition
    @JsDefinitionImport(from = "./app-snippet-does-not-exist.js", exports = "nothing")
    public interface MissingFileSnippetJs extends JsSnippets {

        @JsExpression("return nothing($0);")
        JsFunction call(String text);
    }

    @JsDefinition
    public interface ApplyJs extends JsInvokers {

        @JsExpression("this.textContent = $0();")
        void apply(JsFunction function);
    }

    public SnippetMissingFileView() {
        NativeButton run = new NativeButton("Run",
                event -> getElement().executeJs(ApplyJs.class).apply(
                        JsSnippets.of(MissingFileSnippetJs.class).call("x")));
        add(run);
    }
}
