package org.vaadin.example;

import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.vaadin.flow.server.ContentSecurityPolicy;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;

/**
 * Adds an inline script to every bootstrap page, like an application or an
 * add-on may do, and writes what Vaadin knows about the policy into a meta
 * tag, so that the tests can read it.
 * <p>
 * The script sets {@code window.listenerScriptRan}. Vaadin puts the nonce on
 * it, so it runs when the nonce is the one of the policy that is sent.
 */
@Component
public class PageInfoListener implements VaadinServiceInitListener {

    private static final Logger LOGGER = LoggerFactory
            .getLogger(PageInfoListener.class);

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            String nonce = response.getContentSecurityPolicyNonce();
            ContentSecurityPolicy policy = response.getContentSecurityPolicy();
            LOGGER.info("Bootstrap page {}: nonce={}, policy of Vaadin={}",
                    response.getVaadinRequest().getPathInfo(), nonce, policy);

            Element head = response.getDocument().head();
            head.appendElement("meta").attr("name", "csp-nonce-of-vaadin")
                    .attr("content", String.valueOf(nonce));
            head.appendElement("meta").attr("name", "csp-policy-of-vaadin")
                    .attr("content",
                            policy == null ? "null" : policy.toHeaderValue());
            head.appendElement("script").appendChild(
                    new DataNode("window.listenerScriptRan = true;"));
        });
    }
}
