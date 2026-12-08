package org.vaadin.example.initializers.lazy;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * Reached only by LazyProbeView, so its module is in the chunk of that view.
 */
@JsDefinition
@JsDefinitionImport(from = "./lazy-probe.js")
public interface LazyProbeConnector extends JsModuleInvokers {

    void install(Element element, String label);
}
