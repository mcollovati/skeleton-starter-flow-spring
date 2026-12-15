package com.acme.addon.unbundled;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * S9: called through {@code Page.executeJs(Class)}. Reports what
 * {@code this} is, which must be the same whether the call is bundled or
 * sent as a string.
 */
@JsDefinition
public interface UnbundledPageJs extends JsInvokers {

    @JsExpression("$0.textContent = 'S9:' + (this === null ? 'null' : this === undefined ? 'undefined' : this === window ? 'window' : String(this));")
    void markThis(Element target);
}
