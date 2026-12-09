package org.vaadin.example.pagecalls;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * Element calls with an @OptionalElement method. vaadin/flow#27769 sent them
 * while the element was hidden; vaadin/flow#27810 refuses the interface.
 */
@JsDefinition
public interface ElementOptionalJs extends JsInvokers {

    @OptionalElement
    @JsExpression("this.dataset.marked = $0")
    void markAnyway(String value);

    @JsExpression("this.dataset.marked = $0")
    void mark(String value);
}
