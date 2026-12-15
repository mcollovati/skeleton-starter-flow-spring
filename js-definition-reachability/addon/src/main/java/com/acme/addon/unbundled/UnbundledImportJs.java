package com.acme.addon.unbundled;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * N1: imports a module, which only the build can resolve, so it never runs
 * without the bundle.
 */
@JsDefinition
@JsDefinitionImport(from = "./acme-unbundled-import.js", exports = "unbundledMark")
public interface UnbundledImportJs extends JsInvokers {

    @JsExpression("this.textContent = unbundledMark('N1:');")
    void mark();
}
