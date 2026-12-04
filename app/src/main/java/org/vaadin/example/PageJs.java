package org.vaadin.example;

import com.vaadin.flow.component.page.JavaScriptResult;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * JavaScript that runs on the page, through Page.executeJs(Class).
 */
@JsDefinition
public interface PageJs extends JsInvokers {

    @JsExpression("window.lastCopied = $0; return $0")
    PendingJavaScriptResult rememberCopied(String sku);

    @JsExpression("return navigator.language")
    JavaScriptResult<String> language();
}
