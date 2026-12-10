package org.vaadin.example.pagecalls;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * Two element parameters without @OptionalElement: refused through the page,
 * accepted through an element.
 */
@JsDefinition
public interface TwoOwnersJs extends JsInvokers {

    @JsExpression("this.dataset.linked = ($0 ? $0.id : 'null') + '+' + ($1 ? $1.id : 'null')")
    void link(Element first, Element second);
}
