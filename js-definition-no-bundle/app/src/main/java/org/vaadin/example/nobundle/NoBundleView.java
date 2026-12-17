package org.vaadin.example.nobundle;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.acme.plain.PlainBox;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.Route;

/**
 * One row per case P1-P8. Each row has a PlainBox target, a Run button and a
 * result. The ids are {@code <id>-target}, {@code <id>-run} and
 * {@code <id>-result}.
 */
@Route("")
public class NoBundleView extends Div {

    public NoBundleView() {
        add(new H2("JS definitions without a bundle build (vaadin/flow#27884)"));
        Paragraph status = new Paragraph();
        status.setId("status");
        add(status);
        add(row("p1", "P1 element call", status,
                (box, result) -> box.mark("marked")));
        add(row("p2", "P2 element call with a result", status,
                (box, result) -> box.twice(21, result)));
        add(row("p3", "P3 page call: this", status,
                (box, result) -> box.markThis()));
        add(row("p4", "P4 filter snippet (press x)", status,
                (box, result) -> box.listenForKey("x", result)));
        add(row("p5", "P5 event data snippet (press a key)", status,
                (box, result) -> box.listenWithData(result)));
        add(row("p6", "P6 initializer snippet", status,
                (box, result) -> box.initialize()));
        add(row("p7", "P7 @DomEvent filter and @EventData (press u)", status,
                (box, result) -> box.listenForU(result)));
        add(row("p8", "P8 snippet passed to a call", status,
                (box, result) -> box.callWithMarker()));
    }

    private static Div row(String id, String label, Paragraph status,
            BiConsumer<PlainBox, Consumer<String>> action) {
        PlainBox box = new PlainBox();
        box.setId(id + "-target");
        box.getStyle().set("display", "inline-block").set("min-width", "12em")
                .set("margin", "0 1em").set("border", "1px solid gray");
        Span result = new Span();
        result.setId(id + "-result");
        NativeButton run = new NativeButton("Run", event -> {
            try {
                action.accept(box, result::setText);
                status.setText("called " + id);
            } catch (RuntimeException e) {
                result.setText("failed: " + e);
            }
        });
        run.setId(id + "-run");
        Div row = new Div(new Span(label), box, run, result);
        row.getStyle().set("margin", "0.3em 0");
        return row;
    }
}
