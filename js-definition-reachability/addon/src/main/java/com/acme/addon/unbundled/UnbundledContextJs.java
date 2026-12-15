package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.internal.JsWithExecutionContext;

/**
 * N3: one method gets the execution context (an internal annotation), which
 * only a bundled function has. So the whole definition needs the bundle, also
 * {@link #plainMark()}.
 */
@JsDefinition
public interface UnbundledContextJs extends JsInvokers {

    @JsWithExecutionContext
    @JsExpression("this.textContent = 'N3:context ' + typeof $executionContext;")
    void contextMark();

    @JsExpression("this.textContent = 'N3:plain';")
    void plainMark();
}
