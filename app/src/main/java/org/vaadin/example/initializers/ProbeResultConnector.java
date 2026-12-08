package org.vaadin.example.initializers;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

/**
 * A module call that declares a result, to check that an initializer refuses
 * a subscription to it.
 */
@JsDefinition
@JsDefinitionImport(from = "./initializer-probe.js")
public interface ProbeResultConnector extends JsModuleInvokers {

    PendingJavaScriptResult installWithResult(Element element);
}
