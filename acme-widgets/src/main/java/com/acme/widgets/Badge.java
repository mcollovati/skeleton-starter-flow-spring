package com.acme.widgets;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasText;
import com.vaadin.flow.component.Tag;

/**
 * A badge with a background color.
 */
@Tag("span")
public class Badge extends Component implements HasText {

    public Badge(String text) {
        setText(text);
        getElement().getStyle().set("padding", "2px 8px")
                .set("border-radius", "8px").set("color", "white");
        setColor("gray");
    }

    public void setColor(String color) {
        getElement().executeJs(
                "this.style.backgroundColor = '" + color + "'");
    }
}
