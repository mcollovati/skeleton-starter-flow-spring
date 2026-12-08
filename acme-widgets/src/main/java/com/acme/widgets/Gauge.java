package com.acme.widgets;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.shared.Registration;

/**
 * A horizontal gauge, drawn by the connector in acme-gauge.js. The connector
 * is installed by a JavaScript initializer, and the value goes through calls
 * on the element.
 */
@Tag("div")
public class Gauge extends Component implements HasSize {

    private JsFunction labelFormatter;
    private double value;
    private Registration initializer;

    public Gauge() {
        addInitializer();
    }

    /**
     * Sets the function that formats the label. It gets the value as
     * {@code value}, and returns the text. Declare it in a JsSnippets
     * interface with {@code @JsFunctionParameterNames("value")}. Without one,
     * the label is the value followed by " %".
     */
    public void setLabelFormatter(JsFunction labelFormatter) {
        this.labelFormatter = labelFormatter;
        // The arguments of an initializer are fixed when it is added
        initializer.remove();
        addInitializer();
        if (isAttached()) {
            sendValue();
        }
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
        if (isAttached()) {
            sendValue();
        }
    }

    public double getValue() {
        return value;
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        // A new DOM element after a real detach has no value yet
        sendValue();
    }

    private void addInitializer() {
        initializer = getElement().addJsInitializer(GaugeConnector.class,
                (connector, element) -> connector.init(element,
                        labelFormatter));
    }

    private void sendValue() {
        getElement().executeJs(GaugeJs.class).setValue(value);
    }
}
