package com.acme.widgets;

import com.vaadin.flow.component.html.Div;

/**
 * A box of text that the user can select with one call.
 */
public class CopyBox extends Div {

    public CopyBox(String text) {
        super(text);
        getStyle().set("border", "1px dashed gray").set("padding", "4px");
    }

    /**
     * Selects the text of the box in the browser.
     */
    public void selectAll() {
        getElement().executeJs(WidgetsJs.class).selectAll();
    }
}
