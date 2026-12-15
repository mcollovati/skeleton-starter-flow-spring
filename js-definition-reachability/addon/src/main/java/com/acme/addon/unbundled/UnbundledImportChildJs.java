package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;

/**
 * N2: has no import itself, but extends {@link UnbundledImportJs}, which has
 * one. So the whole definition needs the bundle, also {@link #plainMark()}.
 */
@JsDefinition
public interface UnbundledImportChildJs extends UnbundledImportJs {

    @JsExpression("this.textContent = 'N2:plain';")
    void plainMark();
}
