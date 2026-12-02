package com.acme.widgets;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.function.SerializableConsumer;

/**
 * A text input that saves its value while the user types, once it has more
 * than two characters.
 */
@Tag("input")
public class AutoSaveField extends Component {

    public AutoSaveField(SerializableConsumer<String> onSave) {
        getElement().addEventListener("input",
                event -> onSave.accept(event.getEventData()
                        .get("event.target.value").asString()))
                .setFilter("event.target.value.length > 2")
                .addEventData("event.target.value").debounce(300);
    }
}
