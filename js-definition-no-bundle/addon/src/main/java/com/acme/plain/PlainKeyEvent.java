package com.acme.plain;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;

/**
 * P7: a filter and event data declared as strings in the annotations, which
 * the build puts in the bundle for an event class it reaches.
 */
@DomEvent(value = "keydown", filter = "event.key === 'u' /* P7-filter */")
public class PlainKeyEvent extends ComponentEvent<Component> {

    private final String data;

    public PlainKeyEvent(Component source, boolean fromClient,
            @EventData("'P7:' + event.key /* P7-data */") String data) {
        super(source, fromClient);
        this.data = data;
    }

    public String getData() {
        return data;
    }
}
