package com.acme.plain;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * P3: a page call. Reports what {@code this} is, which is {@code null} for the
 * bundled function and must be the same as a string.
 */
@JsDefinition
public interface PlainPageJs extends JsInvokers {

    @JsExpression("$0.textContent = 'P3:' + (this === null ? 'null' : typeof this); // P3-js")
    void markThis(Element target);
}
