package org.vaadin.example.initializers;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.shared.Registration;

/** A box whose initializers and calls write to the log. */
public class ProbeBox extends Div {

    static final ProbeSnippets JS = JsSnippets.of(ProbeSnippets.class);

    private final String label;
    private Registration registration;

    /** A box without an initializer. */
    public ProbeBox(String label) {
        super(label);
        this.label = label;
    }

    public static ProbeBox installed(String label) {
        return new ProbeBox(label).init(JS.install(label));
    }

    public ProbeBox init(JsFunction initializer) {
        registration = getElement().addJsInitializer(initializer);
        return this;
    }

    public ProbeBox call() {
        return call(label);
    }

    public ProbeBox call(String callLabel) {
        getElement().executeJs(ProbeJs.class).call(callLabel);
        return this;
    }

    public void removeInitializer() {
        registration.remove();
    }
}
