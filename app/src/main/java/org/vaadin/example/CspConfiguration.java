package org.vaadin.example;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vaadin.flow.server.ContentSecurityPolicy;
import com.vaadin.flow.server.VaadinServiceInitListener;

/**
 * Sources that the application needs beyond Vaadin's strict policy.
 */
@Configuration
public class CspConfiguration {

    @Bean
    VaadinServiceInitListener contentSecurityPolicySources() {
        return event -> event.addIndexHtmlRequestListener(response -> {
            ContentSecurityPolicy policy = response
                    .getContentSecurityPolicy();
            if (policy != null) { // null unless contentSecurityPolicy is strict
                // Google Fonts stylesheet of the app shell
                policy.addSources("style-src", "https://fonts.googleapis.com");
                policy.addSources("font-src", "https://fonts.gstatic.com");
                // External image on the reports view
                policy.addSources("img-src", "https://picsum.photos",
                        "https://fastly.picsum.photos"); // redirect target
                // OpenStreetMap IFrame on the reports view. frame-src is not
                // in the default policy, so it falls back to default-src
                // 'self' until it is set. Without vaadin/flow#27618, this
                // blocks the IFrame from the application's own server.
                policy.addSources("frame-src",
                        "https://www.openstreetmap.org");
                // maplibre style and tiles, its stylesheet from unpkg.com and
                // its worker, which it creates from a blob: URL
                policy.addSources("connect-src",
                        "https://demotiles.maplibre.org");
                policy.addSources("style-src", "https://unpkg.com");
                policy.addSources("worker-src", "blob:", "https://unpkg.com");
                // Moved from SecurityHeadersFilter, which must not set the
                // header any more
                policy.addSources("frame-ancestors", "'self'");
            }
        });
    }
}
