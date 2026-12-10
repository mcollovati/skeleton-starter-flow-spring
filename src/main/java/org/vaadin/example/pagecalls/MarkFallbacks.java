package org.vaadin.example.pagecalls;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsStringFallback;

/**
 * The string of an add-on that calls Page.executeJs(String, Object...) with
 * an element, declared as a fallback, as the demo does for the published
 * add-ons in step 9.
 */
@JsDefinition
@JsStringFallback
public interface MarkFallbacks extends JsInvokers {

    @JsExpression("$0.dataset.marked = $1")
    void mark(Element el, String value);
}
