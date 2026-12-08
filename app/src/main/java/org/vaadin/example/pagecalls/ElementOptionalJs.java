package org.vaadin.example.pagecalls;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * Element calls: with @OptionalElement on the method, the call waits for
 * attach but not for visibility (vaadin/flow#27769).
 */
@JsDefinition
public interface ElementOptionalJs extends JsInvokers {

    @OptionalElement
    @JsExpression("this.dataset.marked = $0")
    void markAnyway(String value);

    @JsExpression("this.dataset.marked = $0")
    void mark(String value);
}
