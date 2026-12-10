package org.vaadin.example.pagecalls;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * Element calls: @OptionalElement on a parameter is accepted and has no
 * effect, the element the call runs on still owns it (vaadin/flow#27810).
 */
@JsDefinition
public interface ElementOptionalParamJs extends JsInvokers {

    @JsExpression("this.dataset.marked = $1 + ':' + ($0 ? $0.id : 'null')")
    void markWith(@OptionalElement Element other, String value);
}
