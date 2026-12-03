package org.vaadin.example;

import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.vaadin.example.security.Cases;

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
 * <p>
 * In the {@code warn-report-uri} case, it also adds
 * {@code report-uri /csp-report} to the policy of Vaadin, as the Javadoc of the
 * warn mode suggests (vaadin/flow#27612).
 */
@Component
public class PageInfoListener implements VaadinServiceInitListener {

    private static final Logger LOGGER = LoggerFactory
            .getLogger(PageInfoListener.class);

    private final boolean addReportUri;

    public PageInfoListener(Environment environment) {
        addReportUri = environment.matchesProfiles(Cases.WARN_REPORT_URI,
                Cases.STRICT_REPORT_URI);
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        event.addIndexHtmlRequestListener(response -> {
            String nonce = response.getContentSecurityPolicyNonce();
            ContentSecurityPolicy policy = response.getContentSecurityPolicy();
            if (addReportUri && policy != null) {
                policy.setDirective("report-uri", Cases.REPORT_PATH);
            }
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
