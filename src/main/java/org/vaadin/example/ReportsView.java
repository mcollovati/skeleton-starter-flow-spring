package org.vaadin.example;

import java.util.UUID;

import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.JsModule;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/**
 * One button for each violation of the policy. The violations are made in the
 * browser by {@code violations.js}; "Show server log" shows what reached the
 * server.
 */
@Route("")
@JsModule("./violations.js")
public class ReportsView extends VerticalLayout {

    private final Pre log = new Pre();

    public ReportsView(ServerLog serverLog) {
        add(new H2("Browser-reported CSP violations, vaadin/flow#28101"));

        addCase("image", "Image from another origin (img-src)");
        addCase("shadowImage", "The same in a shadow root");
        addCase("detachedImage", "The same, image never attached to the page");
        addCase("fetchOtherOrigin", "fetch() from another origin (connect-src)");
        addCase("frame", "iframe from another origin (default-src)");
        addCase("inlineScript", "Inline script added by a script: allowed by 'strict-dynamic', no report");
        addCase("inlineHandler", "onclick attribute");
        addCase("evalString", "eval()");
        addCase("newFunction", "new Function()");
        addCase("blobWorker", "Worker from a blob: URL (worker-src)");
        addCase("sameImageTwice", "The same image URL 5 times: one entry");
        addCase("twoEvalsSamePlace",
                "Two different strings, same eval() call: one entry");
        addCase("srcdocFrame", "Image inside a srcdoc iframe");
        addCase("flood",
                "Images from 150 origins: at most 100 for a page, and a note");
        addCase("manyFromOneOrigin", "150 images from one origin: one entry");
        addCase("manyFromOneOriginThenEval",
                "The same, then new Function(): both are logged");
        addCase("forgedLineBreak", "Forged report with a line break");

        addCase("forgedUnicodeLineBreak",
                "Forged report with the line separators U+0085 and U+2028");
        addCase("forgedNull", "Forged report that is null");

        // Click both: the browser reports a handler when it runs
        Html first = new Html(
                "<b id='first-handler' onclick='window.first = 1'>First handler</b>");
        Html second = new Html(
                "<i id='second-handler' onclick='window.second = 2'>Second handler</i>");
        add(new HorizontalLayout(first, second,
                new Span("Two different onclick attributes from Java")));

        Button disabled = new Button("Disable the UI and add an image",
                event -> {
                    event.getSource().getUI().orElseThrow().getElement()
                            .setEnabled(false);
                    Image image = new Image("https://" + UUID.randomUUID()
                            + ".blocked.invalid/disabled.png", "");
                    image.setId("disabled-image");
                    add(image);
                });
        disabled.setId("disable-ui");
        add(disabled);

        Button modal = new Button("Open modal dialog", event -> {
            Dialog dialog = new Dialog("The rest of the UI is inert");
            dialog.add(caseButton("image"));
            dialog.open();
        });
        modal.setId("open-modal");

        Button showLog = new Button("Show server log", event -> log
                .setText(String.join("\n", serverLog.entries())));
        showLog.setId("show-log");

        Anchor plainLog = new Anchor("/server-log", "Plain text log");
        plainLog.setRouterIgnore(true);
        add(new HorizontalLayout(modal, showLog, plainLog), log);
        log.setId("log");
        add(new Paragraph("Add ?early=<any id> to the URL for a violation "
                + "from before Flow's client code has loaded."));
    }

    private void addCase(String name, String description) {
        add(new HorizontalLayout(caseButton(name), new Span(description)));
    }

    private static NativeButton caseButton(String name) {
        NativeButton button = new NativeButton(name);
        // violations.js listens for clicks on these
        button.getElement().setAttribute("data-violation", name);
        return button;
    }
}
