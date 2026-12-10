package org.vaadin.example;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vaadin.flow.server.VaadinServiceInitListener;

/**
 * REPRODUCER ONLY: with {@code repro.no-overrides=true}, adds
 * {@code <meta name="repro-no-overrides">}, which makes csp-overrides.js skip
 * the overrides. This gives the baseline from the same build.
 */
@Configuration
public class NoOverridesSwitch {

    @Bean
    VaadinServiceInitListener noOverridesMetaTag(
            @Value("${repro.no-overrides:false}") boolean noOverrides) {
        return event -> event.addIndexHtmlRequestListener(response -> {
            if (noOverrides) {
                response.getDocument().head().appendElement("meta")
                        .attr("name", "repro-no-overrides");
            }
        });
    }
}
