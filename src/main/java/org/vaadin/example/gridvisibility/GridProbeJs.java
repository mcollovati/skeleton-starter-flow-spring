package org.vaadin.example.gridvisibility;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * An element call on a Grid or another component with a connector. It adds
 * the step and the type of {@code $connector} at the time of the call to
 * {@code data-order}.
 */
@JsDefinition
public interface GridProbeJs extends JsInvokers {

    @JsExpression("this.dataset.order = (this.dataset.order ? this.dataset.order + ',' : '') + $0 + ':' + (typeof this.$connector)")
    void record(String step);
}
