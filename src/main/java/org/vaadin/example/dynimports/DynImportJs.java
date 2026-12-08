package org.vaadin.example.dynimports;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * D1: change {@code ./dyn-v1.js} to {@code ./dyn-v2.js} in the expression,
 * then back. D3: change it to {@code ./dyn-missing.js}, a file that does not
 * exist, then add the file, then back. The build (and the hotswap) has to
 * write the path as {@code Frontend/dyn-v1.js}, or the bundler resolves
 * {@code ./} against the generated folder (vaadin/flow#27738).
 */
@JsDefinition
public interface DynImportJs extends JsInvokers {

    @JsExpression("const m = await import('./dyn-v1.js'); this.textContent = m.version + '(' + $0 + ')';")
    void show(String value);
}
