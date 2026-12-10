package org.vaadin.example;

import java.util.UUID;

import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vaadin.flow.server.VaadinServiceInitListener;

@Configuration
public class ManualCspConfiguration {

    /**
     * Adds {@code <meta name="repro-overrides">} when
     * {@code repro.overrides=true}, which makes content-security-policy.js
     * install the Function and eval() overrides.
     */
    @Bean
    VaadinServiceInitListener overridesSwitch(
            @Value("${repro.overrides:false}") boolean overrides) {
        return event -> event.addIndexHtmlRequestListener(response -> {
            if (overrides) {
                response.getDocument().head().appendElement("meta")
                        .attr("name", "repro-overrides");
            }
        });
    }

    /**
     * The nonce listener of the 25.3 documentation ("Creating Random Nonce"),
     * unchanged, active when {@code repro.manual-nonce=true}.
     */
    @Bean
    VaadinServiceInitListener contentSecurityPolicyNonceInjector(
            @Value("${repro.manual-nonce:false}") boolean manualNonce) {
        return event -> event.addIndexHtmlRequestListener(response -> {
            if (!manualNonce) {
                return;
            }
            if (!response.getVaadinRequest().getService()
                    .getDeploymentConfiguration().isProductionMode()) {
                return; // A strict Content Security Policy works only in production mode
            }
            String nonce = UUID.randomUUID().toString();

            // Make the browser require the nonce for all scripts
            response.getVaadinResponse().setHeader("Content-Security-Policy",
                    "script-src 'nonce-" + nonce + "'");

            // Add the nonce to the scripts and module preloads of the page
            Document document = response.getDocument();
            document.select("script, link[rel=modulepreload]")
                    .attr("nonce", nonce);
            document.head().appendElement("meta")
                    .attr("property", "csp-nonce").attr("nonce", nonce);
        });
    }
}
