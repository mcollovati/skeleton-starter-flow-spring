package org.vaadin.example.pagecalls;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * An element call that reads what the page call of the connector set before.
 */
@JsDefinition
public interface ReadPointsJs extends JsInvokers {

    @JsExpression("this.dataset.seen = this.dataset.points || 'none'")
    void readPoints();

    @JsExpression("return 'pong'")
    com.vaadin.flow.component.page.JavaScriptResult<String> ping();
}
