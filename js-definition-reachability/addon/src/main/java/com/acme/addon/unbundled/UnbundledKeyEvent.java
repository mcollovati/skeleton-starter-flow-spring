package com.acme.addon.unbundled;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;

/**
 * SN6 and SN7: a filter and event data declared as strings in the
 * annotations. The build puts them in the bundle (vaadin/flow#27023,
 * #27000) only for an event class it reaches, and nothing reaches this one.
 */
@DomEvent(value = "keydown", filter = "event.key === 'u' /* SN6: */")
public class UnbundledKeyEvent extends ComponentEvent<Component> {

    private final String data;

    public UnbundledKeyEvent(Component source, boolean fromClient,
            @EventData("'SN7:' + event.key") String data) {
        super(source, fromClient);
        this.data = data;
    }

    public String getData() {
        return data;
    }
}
