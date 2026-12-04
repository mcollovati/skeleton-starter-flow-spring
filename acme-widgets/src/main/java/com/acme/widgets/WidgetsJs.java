package com.acme.widgets;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * JavaScript that the widgets run on their own element.
 */
@JsDefinition
public interface WidgetsJs extends JsInvokers {

    @JsExpression("this.style.backgroundColor = $0")
    void setBackgroundColor(String color);

    @JsExpression("const range = document.createRange();"
            + "range.selectNodeContents(this);"
            + "const selection = window.getSelection();"
            + "selection.removeAllRanges();"
            + "selection.addRange(range);")
    void selectAll();
}
