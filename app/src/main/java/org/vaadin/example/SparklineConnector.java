package org.vaadin.example;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * The connector module sparkline.js. Its init runs as the JavaScript
 * initializer of the element, so it runs again for each new DOM element.
 */
@JsDefinition
@JsDefinitionImport(from = "./sparkline.js")
public interface SparklineConnector extends JsModuleInvokers {

    // Runs this.init($0), where this is the module. Returns the cleanup.
    void init(Element sparkline);
}
