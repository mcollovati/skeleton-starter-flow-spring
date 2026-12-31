package org.vaadin.example;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.internal.AbstractAttachDetachEvent;
import com.vaadin.flow.server.VaadinServiceInitListener;

/**
 * What the detach listeners saw, by run. Kept outside the UI and the session,
 * because most cases end with both of them gone. Shown at
 * {@code /results?run=<run>}.
 */
@RestController
public class Results {

    private static final Map<String, List<String>> RESULTS = new ConcurrentHashMap<>();

    static void add(String run, String line) {
        LoggerFactory.getLogger(Results.class).info("[{}] {}", run, line);
        RESULTS.computeIfAbsent(run, key -> new CopyOnWriteArrayList<>())
                .add(line);
    }

    /** Calls the UI and session getters of the event and records the outcome. */
    static void probe(String run, String name, AbstractAttachDetachEvent event,
            UI expected) {
        add(run, name + ": getUI=" + outcome(
                () -> event.getUI() == expected ? "ok" : "wrong UI")
                + " getSession=" + outcome(() -> event
                        .getSession() == expected.getSession() ? "ok"
                                : "wrong session"));
    }

    private static String outcome(Supplier<String> call) {
        try {
            return call.get();
        } catch (IllegalStateException | NoSuchElementException e) {
            // The second one is thrown before 25.4
            return "exception";
        }
    }

    @GetMapping(path = "/results", produces = MediaType.TEXT_PLAIN_VALUE)
    String results(@RequestParam("run") String run) {
        return String.join("\n", RESULTS.getOrDefault(run, List.of()));
    }

    @Configuration
    static class ErrorRecorder {
        /** Records what reaches the error handler of the session. */
        @Bean
        VaadinServiceInitListener recordErrors() {
            return init -> init.getSource()
                    .addSessionInitListener(event -> event.getSession()
                            .setErrorHandler(error -> {
                                LoggerFactory.getLogger(Results.class)
                                        .error("Error handler",
                                                error.getThrowable());
                                Object run = event.getSession()
                                        .getAttribute("run");
                                add(String.valueOf(run),
                                        "error handler: " + error.getThrowable()
                                                .getClass().getSimpleName());
                            }));
        }
    }
}
