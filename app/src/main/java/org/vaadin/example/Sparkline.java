package org.vaadin.example;

import java.util.List;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;

/**
 * A small line chart, drawn by the connector in sparkline.js. The connector is
 * installed by a JavaScript initializer, and the values go through calls on
 * the element.
 */
@Tag("div")
public class Sparkline extends Component {

    private List<Integer> values = List.of();

    public Sparkline() {
        getElement().addJsInitializer(SparklineConnector.class,
                SparklineConnector::init);
    }

    public void setValues(List<Integer> values) {
        this.values = values;
        if (isAttached()) {
            sendValues();
        }
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        // A new DOM element after a real detach has no values yet
        sendValues();
    }

    private void sendValues() {
        getElement().executeJs(SparklineJs.class).setValues(values);
    }
}
