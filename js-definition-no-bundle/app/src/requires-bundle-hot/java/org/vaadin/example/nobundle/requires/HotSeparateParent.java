package org.vaadin.example.nobundle.requires;

import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * H9 of {@link RequiresBundleHotView}: an interface without
 * {@code @JsDefinition}, in its own file, that the definition
 * {@code RequiresBundleHotView.HotSeparateChildJs} extends. The script adds
 * {@code requiresBundle} here, so the dev loop redefines only this class.
 * Keep the expression on one line: the script edits it with sed.
 */
public interface HotSeparateParent extends JsInvokers {
    @JsExpression(value = "this.textContent = 'H9:v1';")
    void mark();
}
