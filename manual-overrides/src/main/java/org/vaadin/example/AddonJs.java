package org.vaadin.example;

import com.vaadin.flow.component.page.JavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsModuleInvokers;

/** Calls compute() of addon.js, which compiles JavaScript from strings. */
@JsDefinition
@JsDefinitionImport(from = "./addon.js")
public interface AddonJs extends JsModuleInvokers {

    JavaScriptResult<String> compute();
}
