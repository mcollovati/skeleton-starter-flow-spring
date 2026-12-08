package org.vaadin.example.dynimports;

import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;

/**
 * D4: the declaration of the issue (vaadin/flow#27738), passed to
 * {@code Page.addDynamicImport(JsFunction)}. Change
 * {@code ./dyn-snippet-v1.js} to {@code ./dyn-snippet-v2.js}, then back. The
 * module writes its version into the result.
 */
@JsDefinition
public interface DynSnippetJs extends JsSnippets {

    @JsExpression("return import('./dyn-snippet-v1.js');")
    JsFunction load();
}
