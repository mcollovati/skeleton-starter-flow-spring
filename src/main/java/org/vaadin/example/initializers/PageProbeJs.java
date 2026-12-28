package org.vaadin.example.initializers;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/** Page calls that take the element of an initializer as an argument. */
@JsDefinition
public interface PageProbeJs extends JsInvokers {

    @JsExpression(ProbeSnippets.LOG
            + "add('page:' + $1 + ':' + ($0 && $0.$probe ? 'ok' : 'missing'));")
    void call(Element element, String label);

    @JsExpression(ProbeSnippets.LOG
            + "add('page:' + $1 + ':' + ($0 && $0.$probe ? 'ok' : 'missing'));")
    void callOptional(@OptionalElement Element element, String label);
}
