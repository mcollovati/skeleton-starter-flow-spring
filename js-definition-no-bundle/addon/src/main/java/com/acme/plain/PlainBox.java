package com.acme.plain;

import java.util.function.Consumer;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.js.JsSnippets;

/**
 * A component of the add-on whose methods use the definitions. A route that
 * uses this component reaches all of them, so a normal production build puts
 * them in the bundle.
 */
public class PlainBox extends Div {

    private static final PlainSnippets SNIPPETS = JsSnippets
            .of(PlainSnippets.class);

    public PlainBox() {
        super("Not run");
        getElement().setAttribute("tabindex", "0");
    }

    private PlainJs js() {
        return getElement().executeJs(PlainJs.class);
    }

    /** P1: an element call. */
    public void mark(String text) {
        js().mark(text);
    }

    /** P2: an element call with a result. */
    public void twice(int value, Consumer<String> result) {
        js().twice(value).then(doubled -> result.accept("P2:" + doubled),
                error -> result.accept("error: " + error));
    }

    /** P3: a page call. */
    public void markThis() {
        UI.getCurrent().getPage().executeJs(PlainPageJs.class)
                .markThis(getElement());
    }

    /** P4: a listener with a filter snippet. */
    public void listenForKey(String key, Consumer<String> result) {
        getElement()
                .addEventListener("keydown",
                        event -> result.accept("P4:" + event.getType()))
                .setFilterExpression(SNIPPETS.isKey(key));
    }

    /** P5: a listener with an event data snippet. */
    public void listenWithData(Consumer<String> result) {
        var data = SNIPPETS.keyWith("data");
        getElement()
                .addEventListener("keydown",
                        event -> result.accept(event.getEventData(data)))
                .addEventData(data);
    }

    /** P6: an initializer snippet. */
    public void initialize() {
        getElement().addJsInitializer(SNIPPETS.initializer("initialized"));
    }

    /** P7: a component listener with @DomEvent and @EventData. */
    public void listenForU(Consumer<String> result) {
        ComponentUtil.addListener(this, PlainKeyEvent.class,
                event -> result.accept(event.getData()));
    }

    /** P8: a snippet passed to a call. */
    public void callWithMarker() {
        js().callWith(SNIPPETS.marker("snippet"));
    }
}
