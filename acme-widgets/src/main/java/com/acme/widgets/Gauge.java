package com.acme.widgets;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;

/**
 * A horizontal gauge. The connector in acme-gauge.js is reached through the
 * global variable {@code window.acmeGauge}, and compiles the label format
 * with {@code new Function}.
 */
@Tag("div")
@JsModule("./acme-gauge.js")
public class Gauge extends Component implements HasSize {

    private String labelFormat = "value + ' %'";
    private double value;

    /**
     * Sets the JavaScript expression that formats the label from
     * {@code value}, for example {@code "value + ' %'"}.
     */
    public void setLabelFormat(String labelFormat) {
        this.labelFormat = labelFormat;
    }

    public void setValue(double value) {
        this.value = value;
        if (isAttached()) {
            getElement().executeJs("window.acmeGauge.setValue(this, $0)",
                    value);
        }
    }

    public double getValue() {
        return value;
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        getElement().executeJs("window.acmeGauge.init(this, $0)",
                labelFormat);
        getElement().executeJs("window.acmeGauge.setValue(this, $0)", value);
    }
}
