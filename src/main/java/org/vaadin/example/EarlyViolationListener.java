package org.vaadin.example;

import org.springframework.stereotype.Component;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;

/**
 * With {@code ?early=<id>} the page itself has an image from another origin,
 * which the browser reports before Flow's client code has loaded.
 */
@Component
public class EarlyViolationListener implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            String id = response.getVaadinRequest().getParameter("early");
            if (id != null && id.matches("[\\w-]+")) {
                response.getDocument().head()
                        .appendElement("link").attr("rel", "icon")
                        .attr("href", "data:,");
                response.getDocument().body().prependElement("img")
                        .attr("alt", "").attr("src",
                                "https://" + id + ".blocked.invalid/early.png");
            }
        });
    }
}
