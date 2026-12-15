package com.acme.addon.unbundled;

import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * SN3: a call that the application view uses directly, so the bundle has it,
 * given a snippet that the bundle lacks.
 */
@JsDefinition
public interface BundledCallerJs extends JsInvokers {

    @JsExpression("$0(this, 'B-call');")
    void callWith(JsFunction function);
}
