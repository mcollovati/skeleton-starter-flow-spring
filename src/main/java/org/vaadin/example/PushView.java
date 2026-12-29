package org.vaadin.example;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.ui.Transport;

/**
 * Pushes a counter every 500 ms and counts button clicks on the server.
 * <p>
 * Steps: open {@code /?lose=push}, wait until the pushed counter stops (one
 * push message was lost) and click the button within 5 seconds.
 * <p>
 * Expected: about 5 seconds after the lost message the client resynchronizes,
 * the click is counted once and the counter goes on. Actual, without the fix:
 * the client sends the click again every 5 seconds and the UI hangs.
 */
@Route("")
public class PushView extends VerticalLayout implements BeforeEnterObserver {

    // A daemon thread, so it does not keep the JVM alive after shutdown.
    private static final ScheduledExecutorService TICKER = Executors
            .newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "push-counter");
                thread.setDaemon(true);
                return thread;
            });

    private final Span counter = new Span("0");
    private final Span clicks = new Span("0");
    private ScheduledFuture<?> task;
    private int counterValue;
    private int clickCount;

    public PushView() {
        counter.setId("counter");
        clicks.setId("clicks");
        NativeButton button = new NativeButton("Click",
                event -> clicks.setText(String.valueOf(++clickCount)));
        button.setId("click");
        add(new Paragraph("Pushed counter, +1 every 500 ms:"), counter, button,
                new Paragraph("Clicks counted on the server:"), clicks);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        List<String> transport = event.getLocation().getQueryParameters()
                .getParameters().get("transport");
        if (transport != null && !transport.isEmpty()) {
            event.getUI().getPushConfiguration()
                    .setTransport(Transport.valueOf(transport.get(0)));
        }
    }

    @Override
    protected void onAttach(AttachEvent event) {
        UI ui = event.getUI();
        task = TICKER.scheduleAtFixedRate(
                () -> ui.access(() -> counter
                        .setText(String.valueOf(++counterValue))),
                500, 500, TimeUnit.MILLISECONDS);
    }

    @Override
    protected void onDetach(DetachEvent event) {
        task.cancel(false);
    }
}
