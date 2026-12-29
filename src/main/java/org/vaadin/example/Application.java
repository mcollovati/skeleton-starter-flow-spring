package org.vaadin.example;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.component.page.Inline;
import com.vaadin.flow.component.page.Push;
import com.vaadin.flow.server.AppShellSettings;
import com.vaadin.flow.shared.ui.Transport;
import com.vaadin.flow.theme.lumo.Lumo;

/**
 * Reproducer for vaadin/flow#28174: with the {@code WEBSOCKET} transport the UI
 * hangs when a push message is lost while a client message is pending.
 * <p>
 * {@code lossy-push.js} is inlined into the page before the Flow client starts.
 * It loses messages of the push WebSocket, as a bad connection does.
 */
@SpringBootApplication
@Push(transport = Transport.WEBSOCKET)
@StyleSheet(Lumo.STYLESHEET)
public class Application implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }

    @Override
    public void configurePage(AppShellSettings settings) {
        settings.addInlineWithContents(Inline.Position.PREPEND,
                readResource("/lossy-push.js"), Inline.Wrapping.JAVASCRIPT);
    }

    private static String readResource(String name) {
        try (InputStream in = Application.class.getResourceAsStream(name)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
