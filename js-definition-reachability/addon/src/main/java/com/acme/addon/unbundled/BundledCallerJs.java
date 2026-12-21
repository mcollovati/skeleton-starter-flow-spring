package com.acme.addon.unbundled;

import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * SN3, SN10, SN11 and SN13: calls that the application view uses directly, so
 * the bundle has them, given a snippet that the bundle lacks.
 */
@JsDefinition
public interface BundledCallerJs extends JsInvokers {

    @JsExpression("$0(this, 'B-call');")
    void callWith(JsFunction function);

    // SN10c: passes the separator
    @JsExpression("$0(this, '|');")
    void callWithSeparator(JsFunction function);

    // SN13a: gets a snippet, but does not call it
    @JsExpression("this.textContent = 'SN13:decoded';")
    void ignore(JsFunction function);

    // SN13b: calls a snippet and shows what it throws
    @JsExpression("try { $0(this, 'B-call'); this.textContent = 'SN13:no error'; } catch (e) { this.textContent = 'SN13:' + (String(e.message).startsWith('Could not compile') ? 'compile error' : e.message); }")
    void callCatching(JsFunction function);
}
