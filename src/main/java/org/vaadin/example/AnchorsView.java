package org.vaadin.example;

import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;

/** One anchor for each {@link AnchorCase}. */
@Route("anchors")
public class AnchorsView extends VerticalLayout {

    static final String LISTENER_CALLED = "listener called";

    /** What the click listener reports. */
    final Div message = new Div();

    public AnchorsView() {
        setId("anchors-view");
        message.setId("message");
        for (AnchorCase link : AnchorCase.values()) {
            Anchor anchor = new Anchor();
            anchor.setText(link.id());
            // Does not refuse the custom scheme
            anchor.setUnsafeHref(link.href());
            anchor.setId(link.id());
            anchor.setDownload(link == AnchorCase.DOWNLOAD);
            if (link == AnchorCase.UPPER_CASE_TARGET) {
                anchor.setTarget("_SELF");
            }
            if (link == AnchorCase.CLICK_LISTENER) {
                anchor.getElement()
                        .addEventListener("click",
                                event -> message.setText(LISTENER_CALLED))
                        .preventDefault();
            }
            add(anchor);
        }
        add(message);
    }
}
