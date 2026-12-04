package com.acme.widgets;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.js.JsSnippets;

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
                .setFilterExpression(
                        JsSnippets.of(WidgetsEventJs.class).longerThanTwo())
                .addEventDataPath("event.target.value").debounce(300);
    }
}
