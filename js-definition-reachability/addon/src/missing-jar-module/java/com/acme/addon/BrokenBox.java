package com.acme.addon;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * A component of a broken add-on (vaadin/flow#27568): its definition imports
 * {@code ./acme-broken-missing.js}, which is not in the jar. The other import,
 * {@code ./acme-format.js}, is in the jar. Added by the
 * {@code missing-jar-module} profile of the add-on only.
 * <p>
 * An application that uses this component must fail to build, and the error
 * must name this definition. An application that has the jar but does not use
 * the component must still build in production mode.
 */
public class BrokenBox extends Div {

    public BrokenBox(String text) {
        super(text);
    }

    public BrokenBoxJs js() {
        return getElement().executeJs(BrokenBoxJs.class);
    }

    @JsDefinition
    @JsDefinitionImport(from = "./acme-format.js", defaultExport = "format")
    @JsDefinitionImport(from = "./acme-broken-missing.js", exports = "paint")
    public interface BrokenBoxJs extends JsInvokers {

        @JsExpression("paint(this, format($0));")
        void show(String text);
    }
}
