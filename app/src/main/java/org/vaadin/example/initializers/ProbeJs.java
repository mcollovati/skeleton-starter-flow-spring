package org.vaadin.example.initializers;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * An element call that needs the connector that the initializer installs.
 */
@JsDefinition
public interface ProbeJs extends JsInvokers {

    @JsExpression("(window.__initLog = window.__initLog || []).push('call:' + $0 + ':' + (this.$probe ? 'ok' : 'missing'))")
    void call(String label);

    @JsExpression("return 1")
    PendingJavaScriptResult one();
}
