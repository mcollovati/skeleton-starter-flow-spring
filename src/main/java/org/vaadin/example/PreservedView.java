package org.vaadin.example;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PreserveOnRefresh;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;

/**
 * A refresh moves the view and its open dialog to a new UI. "remove" then
 * detaches the dialog from that new UI.
 */
@Route("preserved")
@PreserveOnRefresh
public class PreservedView extends Div implements HasUrlParameter<String> {

    private String run;
    private UI attachedTo;
    private final Dialog dialog = new Dialog();

    public PreservedView() {
        Span inner = new Span("inner");
        inner.setId("inner");
        // The UI current at the time of the detach caused by a refresh is
        // already the new one
        inner.addAttachListener(e -> attachedTo = e.getUI());
        inner.addDetachListener(
                e -> Results.probe(run, "inner", e, attachedTo));
        dialog.add(inner);
        dialog.setModal(false);
        NativeButton open = new NativeButton("open", e -> dialog.open());
        open.setId("open");
        NativeButton remove = new NativeButton("remove",
                e -> dialog.removeFromParent());
        remove.setId("remove");
        add(open, remove);
    }

    @Override
    public void setParameter(BeforeEvent event, String run) {
        this.run = run;
        VaadinSession.getCurrent().setAttribute("run", run);
    }
}
