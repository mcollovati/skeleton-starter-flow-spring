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
        getElement().executeJs("const range = document.createRange();"
                + "range.selectNodeContents(this);"
                + "const selection = window.getSelection();"
                + "selection.removeAllRanges();"
                + "selection.addRange(range);");
    }
}
