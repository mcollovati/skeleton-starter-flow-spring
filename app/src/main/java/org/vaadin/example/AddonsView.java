package org.vaadin.example;

import org.vaadin.addons.maplibre.MapLibre;
import org.vaadin.firitin.components.RichText;
import org.vaadin.firitin.components.messagelist.MarkdownMessage;
import org.vaadin.firitin.components.orderedlayout.VScroller;
import org.vaadin.firitin.util.WebStorage;
import org.vaadin.stefan.fullcalendar.FullCalendar;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Published add-ons: flow-viritin, maplibre and vaadin-fullcalendar.
 */
@Route(value = "addons", layout = MainLayout.class)
@AnonymousAllowed
@PageTitle("Add-ons")
public class AddonsView extends VerticalLayout {

    public AddonsView() {
        add(new H2("Published add-ons"));

        // flow-viritin
        add(new H3("flow-viritin"));
        RichText rich = new RichText()
                .withSafeHtml("<p>Hello <b>Viritin</b></p>");
        rich.setId("rich");
        add(rich);

        Div tall = new Div("top");
        tall.setHeight("2000px");
        VScroller scroller = new VScroller(tall);
        scroller.setId("scroller");
        scroller.setHeight("150px");
        Span end = new Span();
        end.setId("scroll-end");
        scroller.addScrollToEndListener(e -> end.setText("end reached"));
        Button scroll = new Button("Scroll down",
                e -> scroller.setScrollTop(1900));
        scroll.setId("scroll");
        add(scroller, new HorizontalLayout(scroll, end));

        Span stored = new Span();
        stored.setId("stored");
        Button store = new Button("Store", e -> {
            WebStorage.setItem("acme-csp", "works");
            WebStorage.getItem("acme-csp", stored::setText);
        });
        store.setId("store");
        add(new HorizontalLayout(store, stored));

        MarkdownMessage markdown = new MarkdownMessage("# Hello Markdown",
                "Bot");
        markdown.setId("markdown");
        add(markdown);

        // maplibre
        add(new H3("maplibre"));
        MapLibre map = new MapLibre();
        map.setId("map");
        map.setHeight("250px");
        map.setWidth("400px");
        map.setCenter(22.3, 60.45);
        map.setZoomLevel(5);
        // No marker: maplibre 2.1.1 sends the marker script with a new UUID
        // each time, so no fallback can match it. Only the add-on can fix it.
        add(map);

        // vaadin-fullcalendar
        add(new H3("vaadin-fullcalendar"));
        FullCalendar calendar = new FullCalendar();
        calendar.setId("calendar");
        calendar.setHeight("400px");
        add(calendar);
    }
}
