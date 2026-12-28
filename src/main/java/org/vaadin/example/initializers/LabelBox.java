package org.vaadin.example.initializers;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.shared.Registration;

/**
 * A component that replaces its initializer when a setting changes, as the
 * gauge of the branch demo/js-initializer-27771 does.
 */
public class LabelBox extends Div {

    private Registration initializer;
    private int value;

    public LabelBox(String unit, int value) {
        setUnit(unit);
        setValue(value);
    }

    public final void setUnit(String unit) {
        if (initializer != null) {
            initializer.remove();
        }
        initializer = getElement().addJsInitializer(
                JsSnippets.of(ProbeSnippets.class).labelConnector(unit));
        setValue(value);
    }

    public final void setValue(int value) {
        this.value = value;
        getElement().executeJs(ProbeJs.class).setLabelValue(value);
    }

    public int getValue() {
        return value;
    }
}
