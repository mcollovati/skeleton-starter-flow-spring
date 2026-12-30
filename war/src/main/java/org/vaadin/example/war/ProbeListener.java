package org.vaadin.example.war;

import org.vaadin.example.ui.ConfigurationProbe;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;

/** Prints the configuration when the application starts in the container. */
public class ProbeListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        System.out.println(ConfigurationProbe
                .describe(event.getSource().getContext()));
    }
}
