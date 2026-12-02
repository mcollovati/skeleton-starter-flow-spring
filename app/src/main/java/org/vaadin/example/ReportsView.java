package org.vaadin.example;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.ComponentEventListener;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.IFrame;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Input;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.shared.Registration;

@Route(value = "reports", layout = MainLayout.class)
@PageTitle("Reports")
public class ReportsView extends VerticalLayout {

    private static final ReportSnippets SNIPPETS = JsSnippets
            .of(ReportSnippets.class);

    private final Span language = new Span();
    private final Span escaped = new Span();

    public ReportsView() {
        add(new H2("Reports"));

        // A report area that tracks its own width with an initializer
        Div report = new Div("Quarterly report. Press Ctrl+P inside to mark it printed.");
        report.setId("report");
        report.getElement().setAttribute("tabindex", "0");
        report.getStyle().set("border", "1px solid #ccc").set("padding", "8px");
        report.getElement().addJsInitializer(SNIPPETS.trackWidth());
        // Keyboard handler as a JsFunction compiled from a string
        report.getElement().callJsFunction("addEventListener", "keydown",
                SNIPPETS.markPrintedOnCtrlP(report.getElement()));
        add(report);

        // Print button with an inline event handler attribute
        NativeButton print = new NativeButton("Print");
        print.setId("print");
        print.getElement().addJsInitializer(SNIPPETS.printOnClick());
        add(print);

        // Browser language through the page
        language.setId("language");
        add(new HorizontalLayout(new Span("Browser language:"), language));

        // Own component with a declared @DomEvent filter (works unchanged)
        EscapeInput escapeInput = new EscapeInput();
        escapeInput.setId("escape-input");
        escapeInput.addEscapeListener(e -> escaped.setText("escape pressed"));
        escaped.setId("escaped");
        add(new HorizontalLayout(escapeInput, escaped));

        // External resources
        Image logo = new Image("https://picsum.photos/id/10/120/80",
                "External image");
        logo.setId("external-image");
        IFrame map = new IFrame(
                "https://www.openstreetmap.org/export/embed.html?bbox=24.9,60.1,25.0,60.2");
        map.setId("external-iframe");
        map.setWidth("300px");
        map.setHeight("200px");
        // IFrame from the application's own server: frame-src falls back to
        // default-src 'self' until addSources creates frame-src (vaadin/flow#27617)
        IFrame localFrame = new IFrame("local-frame.html");
        localFrame.setId("local-iframe");
        localFrame.setWidth("300px");
        localFrame.setHeight("60px");
        add(logo, map, localFrame);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        // Extra scripts for the report page, loaded on demand
        attachEvent.getUI().getPage().addDynamicImport(SNIPPETS.reportExtras());
        attachEvent.getUI().getPage().executeJs(PageJs.class).language()
                .then(String.class, language::setText);
    }

    /** An input that fires an event when Escape is pressed. */
    public static class EscapeInput extends Input {

        public Registration addEscapeListener(
                ComponentEventListener<EscapeEvent> listener) {
            return addListener(EscapeEvent.class, listener);
        }
    }

    @DomEvent(value = "keydown", filter = "event.key === 'Escape'")
    public static class EscapeEvent extends ComponentEvent<EscapeInput> {

        public EscapeEvent(EscapeInput source, boolean fromClient) {
            super(source, fromClient);
        }
    }
}
