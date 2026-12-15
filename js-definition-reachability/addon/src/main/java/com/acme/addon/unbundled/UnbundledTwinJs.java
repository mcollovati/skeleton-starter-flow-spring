package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * S13: the same JavaScript and parameters as {@link BundledTwinJs}, so the
 * same function identifier, which the bundle has. The call must use the
 * bundled function in every CSP mode, and nothing is reported.
 */
@JsDefinition
public interface UnbundledTwinJs extends JsInvokers {

    @JsExpression("this.textContent = 'S13:' + $0;")
    void twin(String value);
}
