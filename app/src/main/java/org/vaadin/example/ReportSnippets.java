package org.vaadin.example;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsFunctionParameterNames;
import com.vaadin.flow.js.JsSnippets;

@JsDefinition
public interface ReportSnippets extends JsSnippets {

    /** Initializer that keeps data-width up to date. */
    @JsExpression("const observer = new ResizeObserver(() => this.dataset.width = this.offsetWidth);"
            + "observer.observe(this);"
            + "return () => observer.disconnect();")
    JsFunction trackWidth();

    /** keydown listener that marks the report printed on Ctrl+P. */
    @JsExpression("if (event.ctrlKey && event.key === 'p') {"
            + " event.preventDefault(); $0.dataset.printed = 'yes';"
            + " $0.textContent = 'Quarterly report: marked as printed'; }")
    @JsFunctionParameterNames("event")
    JsFunction markPrintedOnCtrlP(Element report);

    /** Dynamic import of the extra report script. */
    @JsExpression("return import('Frontend/report-extras.js')")
    JsFunction reportExtras();

    /**
     * Initializer that replaces the inline onclick attribute of the print
     * button.
     */
    @JsExpression("const onClick = () => { document.body.dataset.printClicked = 'yes'; this.textContent = 'Printed'; };"
            + "this.addEventListener('click', onClick);"
            + "return () => this.removeEventListener('click', onClick);")
    JsFunction printOnClick();
}
