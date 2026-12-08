package org.vaadin.example.pagecalls;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * @OptionalElement on a parameter that is not an element: refused when the
 * proxy is created.
 */
@JsDefinition
public interface MisplacedOptionalJs extends JsInvokers {

    @JsExpression("document.title = $0")
    void title(@OptionalElement String title);
}
