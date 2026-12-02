package org.vaadin.example;

import java.util.List;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.dependency.JsModule;

/**
 * A small line chart, drawn by the connector in sparkline.js, which the Java
 * code reaches through the global variable {@code window.Acme.sparkline}.
 */
@Tag("div")
@JsModule("./sparkline.js")
public class Sparkline extends Component {

    private List<Integer> values = List.of();

    public void setValues(List<Integer> values) {
        this.values = values;
        if (isAttached()) {
            getElement().executeJs("window.Acme.sparkline.update(this, $0)",
                    values);
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        getElement().executeJs("window.Acme.sparkline.init(this, $0)",
                values);
    }
}
