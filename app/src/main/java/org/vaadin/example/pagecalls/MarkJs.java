package org.vaadin.example.pagecalls;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.page.JavaScriptResult;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * Page calls (Page.executeJs(Class)) with element and component parameters,
 * for vaadin/flow#27769.
 */
@JsDefinition
public interface MarkJs extends JsInvokers {

    // Owner: el. Held while el is hidden or not attached.
    @JsExpression("if ($0) { $0.dataset.marked = $1 } else { window.__nullMarks = (window.__nullMarks || 0) + 1 }")
    void mark(Element el, String value);

    // Owner: the component. Held while it is hidden.
    @JsExpression("$0.dataset.marked = $1")
    void markComponent(Component component, String value);

    // Owner: owner. The other element does not hold the call.
    @JsExpression("if ($1) { $1.dataset.marked = $2 } $0.dataset.marked = $2")
    void markBoth(Element owner, @OptionalElement Element other, String value);

    // Waits for no element.
    @OptionalElement
    @JsExpression("if ($0) { $0.dataset.marked = $1 } else { window.__nullMarks = (window.__nullMarks || 0) + 1 }")
    void markAnyway(Element el, String value);

    // An answer from a call for an element.
    @JsExpression("return 'pong'")
    JavaScriptResult<String> ping(Element el);
}
