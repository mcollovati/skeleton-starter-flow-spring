package org.vaadin.example;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

@JsDefinition
public interface ScrollJs extends JsInvokers {

    @JsExpression("this.scrollTop = $0")
    void scrollTo(int position);
}
