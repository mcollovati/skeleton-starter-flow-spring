package org.vaadin.example;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import jakarta.annotation.PostConstruct;

import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.vaadin.example.security.Cases;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;

import com.vaadin.flow.server.communication.IndexHtmlRequestHandler;

/**
 * Test support for the cases of vaadin/flow#27612, so that the tests can see
 * what the browser and the server report:
 * <ul>
 * <li>{@code POST /csp-report}: collects the violation reports that the
 * browser sends to the {@code report-uri} of the policy
 * ({@code warn-report-uri}). {@code GET /csp-report} lists them.</li>
 * <li>{@code GET /csp-warnings}: lists the warnings that
 * {@code IndexHtmlRequestHandler} logged
 * ({@code warn-existing-report-only}).</li>
 * </ul>
 * The paths have their own filter chain, see
 * {@code security.TestSupportSecurity}.
 */
@RestController
public class CspReportController {

    private final List<String> reports = new CopyOnWriteArrayList<>();
    private final List<String> warnings = new CopyOnWriteArrayList<>();

    @PostConstruct
    void captureWarnings() {
        Logger logger = (Logger) LoggerFactory
                .getLogger(IndexHtmlRequestHandler.class);
        AppenderBase<ILoggingEvent> appender = new AppenderBase<>() {
            @Override
            protected void append(ILoggingEvent event) {
                if (event.getLevel().isGreaterOrEqual(Level.WARN)) {
                    warnings.add(event.getFormattedMessage());
                }
            }
        };
        appender.setContext(logger.getLoggerContext());
        appender.start();
        logger.addAppender(appender);
    }

    @PostMapping(Cases.REPORT_PATH)
    public void report(@RequestBody String body) {
        reports.add(body);
    }

    @GetMapping(Cases.REPORT_PATH)
    public List<String> reports() {
        return reports;
    }

    @GetMapping(Cases.WARNINGS_PATH)
    public List<String> warnings() {
        return warnings;
    }
}
