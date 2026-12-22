package org.vaadin.example.nobundle.requires;

import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * H10 of {@link RequiresBundleHotView}: an interface without
 * {@code @JsDefinition}, in its own file, that the definition
 * {@code RequiresBundleHotView.HotIdeChildJs} extends. The script adds
 * {@code requiresBundle} here, with apply --no-restart, as an IDE hotswap.
 * Keep the expression on one line: the script edits it with sed.
 */
public interface HotIdeParent extends JsInvokers {
    @JsExpression(value = "this.textContent = 'H10:v1';")
    void mark();
}
