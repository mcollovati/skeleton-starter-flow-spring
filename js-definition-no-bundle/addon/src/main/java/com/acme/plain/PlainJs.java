package com.acme.plain;

import com.vaadin.flow.component.page.JavaScriptResult;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * Element calls without imports, so they can run without the bundle. The
 * marker comments let the test find the JavaScript in a UIDL response when
 * it is sent as a string.
 */
@JsDefinition
public interface PlainJs extends JsInvokers {

    // P1
    @JsExpression("this.textContent = 'P1:' + $0; // P1-js")
    void mark(String text);

    // P2
    @JsExpression("return $0 * 2; // P2-js")
    JavaScriptResult<Integer> twice(int value);

    // P8: a snippet passed to a call
    @JsExpression("$0(this, 'call'); // P8-js")
    void callWith(JsFunction function);
}
