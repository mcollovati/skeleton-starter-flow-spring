package org.vaadin.example;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

@JsDefinition
public interface OutlineJs extends JsInvokers {

    @JsExpression("this.style.outline = '2px solid ' + $0")
    void setOutlineColor(String color);
}
