package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * S13: used by the application view, so the bundle carries it.
 * {@link UnbundledTwinJs} declares the same JavaScript.
 */
@JsDefinition
public interface BundledTwinJs extends JsInvokers {

    @JsExpression("this.textContent = 'S13:' + $0;")
    void twin(String value);
}
