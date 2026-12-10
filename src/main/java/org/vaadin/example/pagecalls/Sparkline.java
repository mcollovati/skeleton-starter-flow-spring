package org.vaadin.example.pagecalls;

import java.util.List;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;

/**
 * A small line chart, drawn by the connector in sparkline.js.
 */
@Tag("div")
public class Sparkline extends Component {

    private List<Integer> values = List.of();

    public void setValues(List<Integer> values) {
        this.values = values;
        getUI().ifPresent(ui -> ui.getPage()
                .executeModuleJs(SparklineConnector.class)
                .update(getElement(), values));
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        attachEvent.getUI().getPage()
                .executeModuleJs(SparklineConnector.class)
                .init(getElement(), values);
    }
}
