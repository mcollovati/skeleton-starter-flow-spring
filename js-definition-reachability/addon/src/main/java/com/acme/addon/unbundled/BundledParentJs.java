package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * S12: a definition that the application view uses directly, so the bundle
 * carries it. {@link UnbundledChildJs} extends it.
 */
@JsDefinition
public interface BundledParentJs extends JsInvokers {

    @JsExpression("this.dataset.parent = $0; // S12-parent:")
    void parentMark(String value);
}
