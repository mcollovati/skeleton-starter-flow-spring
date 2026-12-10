package org.vaadin.example.gridvisibility;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * A call through the page with the Grid as argument (no
 * {@code @OptionalElement}): since vaadin/flow#27810 it waits while the Grid
 * is hidden, as an element call does. Writes like {@link GridProbeJs}.
 */
@JsDefinition
public interface PageGridProbeJs extends JsInvokers {

    @JsExpression("$0.dataset.order = ($0.dataset.order ? $0.dataset.order + ',' : '') + $1 + ':' + (typeof $0.$connector)")
    void record(Element grid, String step);
}
