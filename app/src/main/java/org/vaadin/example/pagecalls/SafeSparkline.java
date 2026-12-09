package org.vaadin.example.pagecalls;

import java.util.List;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;

/**
 * Sparkline with an owner-less setup call on attach and the data in a held
 * call (case S).
 */
@Tag("div")
public class SafeSparkline extends Component {

    private List<Integer> values = List.of();

    public void setValues(List<Integer> values) {
        this.values = values;
        getUI().ifPresent(ui -> ui.getPage()
                .executeModuleJs(SafeSparklineConnector.class)
                .update(getElement(), values));
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        SafeSparklineConnector connector = attachEvent.getUI().getPage()
                .executeModuleJs(SafeSparklineConnector.class);
        connector.setup(getElement());
        connector.update(getElement(), values);
    }
}
