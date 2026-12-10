package com.acme.widgets;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.dom.JsFunction;

/**
 * A horizontal gauge, drawn by the connector in acme-gauge.js.
 */
@Tag("div")
public class Gauge extends Component implements HasSize {

    private JsFunction labelFormatter;
    private double value;

    /**
     * Sets the function that formats the label. It gets the value as
     * {@code value}, and returns the text. Declare it in a JsSnippets
     * interface with {@code @JsFunctionParameterNames("value")}. Without one,
     * the label is the value followed by " %".
     */
    public void setLabelFormatter(JsFunction labelFormatter) {
        this.labelFormatter = labelFormatter;
    }

    /**
     * Sets the JavaScript expression that formats the label from
     * {@code value}.
     *
     * @deprecated the browser compiles the expression, which a strict
     *             Content Security Policy blocks. Use
     *             {@link #setLabelFormatter(JsFunction)}.
     */
    @Deprecated
    public void setLabelFormat(String labelFormat) {
        setLabelFormatter(JsFunction.of("return " + labelFormat + ";")
                .withArguments("value"));
    }

    public void setValue(double value) {
        this.value = value;
        getUI().ifPresent(ui -> ui.getPage()
                .executeModuleJs(GaugeConnector.class)
                .setValue(getElement(), value));
    }

    public double getValue() {
        return value;
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        GaugeConnector connector = attachEvent.getUI().getPage()
                .executeModuleJs(GaugeConnector.class);
        connector.init(getElement(), labelFormatter);
        connector.setValue(getElement(), value);
    }
}
