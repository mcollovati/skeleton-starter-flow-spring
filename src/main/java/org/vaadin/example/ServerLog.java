package org.vaadin.example;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import jakarta.annotation.PostConstruct;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Keeps what is logged at WARN or above since the start of the server, and
 * serves it on {@code /server-log}, one entry on each line.
 */
@RestController
public class ServerLog extends AppenderBase<ILoggingEvent> {

    private final List<String> entries = new CopyOnWriteArrayList<>();

    @PostConstruct
    void register() {
        Logger root = (Logger) LoggerFactory
                .getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        setContext(root.getLoggerContext());
        start();
        root.addAppender(this);
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (event.getLevel().levelInt >= ch.qos.logback.classic.Level.WARN_INT) {
            String logger = event.getLoggerName();
            String cause = event.getThrowableProxy() == null ? ""
                    : " | " + event.getThrowableProxy().getClassName() + ": "
                            + event.getThrowableProxy().getMessage();
            // A line break inside an entry is shown as <LF> or <CR>
            entries.add((event.getLevel() + " "
                    + logger.substring(logger.lastIndexOf('.') + 1) + " - "
                    + event.getFormattedMessage() + cause)
                    .replace("\n", "<LF>").replace("\r", "<CR>"));
        }
    }

    public List<String> entries() {
        return entries;
    }

    @GetMapping(value = "/server-log", produces = MediaType.TEXT_PLAIN_VALUE
            + ";charset=UTF-8")
    public String log() {
        return String.join("\n", entries);
    }
}
