package com.vaadin.flow.component.contextmenu;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.OptionalElement;

/**
 * NEGATIVE CONTROL ONLY: the target connector installed with a page call
 * whose target is an optional element, so it is sent even while the target is
 * hidden.
 */
@JsDefinition
interface LeakyContextMenuJs extends JsInvokers {

    @JsExpression("""
            if ($0) {
                window.Vaadin.Flow.contextMenuTargetConnector.init($0);
                $0.$contextMenuTargetConnector.updateOpenOn($1);
            }""")
    PendingJavaScriptResult initTargetConnector(@OptionalElement Element target,
            String openOn);
}
