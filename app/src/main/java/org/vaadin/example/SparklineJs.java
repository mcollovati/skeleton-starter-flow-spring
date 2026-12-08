package org.vaadin.example;

import java.util.List;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * Calls on the element of a Sparkline, through the connector that the
 * initializer installed. Element calls wait while the element is hidden, so
 * the values of a hidden sparkline are not sent.
 */
@JsDefinition
public interface SparklineJs extends JsInvokers {

    @JsExpression("this.$sparkline.setValues($0)")
    void setValues(List<Integer> values);
}
