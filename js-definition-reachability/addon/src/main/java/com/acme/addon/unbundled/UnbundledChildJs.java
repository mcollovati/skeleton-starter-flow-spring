package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;

/**
 * S12: extends the bundled {@link BundledParentJs}. The inherited method must
 * use the bundled function, only {@link #childMark()} is sent as a string.
 */
@JsDefinition
public interface UnbundledChildJs extends BundledParentJs {

    @JsExpression("this.textContent = 'S12:' + this.dataset.parent;")
    void childMark();
}
