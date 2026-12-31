package org.vaadin.example;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinSession;

/**
 * One case of {@link DetachCase}, at {@code /case/<case>/<run>}. The "open"
 * button prepares the case; "remove", a refresh, "navigate" or "invalidate"
 * detaches the components.
 */
@Route("case/:name/:run")
public class CaseView extends Div implements BeforeEnterObserver {

    private DetachCase detachCase;
    private String run;
    private Runnable onViewDetach = () -> {
    };
    private final Div area = new Div();
    private final Div live = new Div();
    private final Span clicks = new Span("0");

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        detachCase = DetachCase.valueOf(
                event.getRouteParameters().get("name").orElseThrow());
        run = event.getRouteParameters().get("run").orElseThrow();
        VaadinSession.getCurrent().setAttribute("run", run);
        removeAll();
        live.setId("live");
        clicks.setId("clicks");
        add(button("open", this::open),
                button("remove", () -> remove(area)),
                button("navigate", () -> UI.getCurrent()
                        .navigate(OtherView.class)),
                button("invalidate", () -> VaadinSession.getCurrent()
                        .getSession().invalidate()),
                button("ping", () -> clicks.setText(String.valueOf(
                        Integer.parseInt(clicks.getText()) + 1))),
                clicks, area, live);
    }

    @Override
    protected void onDetach(DetachEvent event) {
        onViewDetach.run();
    }

    private void open() {
        UI ui = UI.getCurrent();
        switch (detachCase) {
        case ISSUE_DIALOG_CLOSE -> {
            // The code of vaadin/flow#20685
            Dialog dialog = new Dialog("lorem ipsum") {
                @Override
                protected void onDetach(DetachEvent detachEvent) {
                    Results.add(run, "dialog hook: " + (detachEvent
                            .getUI() == ui ? "ok" : "wrong UI"));
                    super.onDetach(detachEvent);
                }
            };
            openDialog(dialog, false);
            onViewDetach = dialog::close;
        }
        case DIALOG_REMOVE -> {
            Dialog dialog = probedDialog(ui);
            openDialog(dialog, false);
            onViewDetach = dialog::removeFromParent;
        }
        case MODAL_DIALOG_REMOVE -> {
            Dialog dialog = probedDialog(ui);
            openDialog(dialog, true);
            onViewDetach = dialog::removeFromParent;
        }
        case NOTIFICATION -> {
            Notification notification = new Notification(
                    probed(new Span("text"), "content", ui));
            notification.setDuration(0);
            notification.addDetachListener(
                    e -> Results.probe(run, "notification", e, ui));
            notification.open();
        }
        case SIBLING_REMOVED -> {
            Div box = probed(new Div(probed(new Span("inner"), "inner", ui)),
                    "box", ui);
            Div remover = new Div();
            remover.addDetachListener(e -> box.removeFromParent());
            area.add(box, remover);
        }
        case REMOVES_ITSELF -> {
            Div box = new Div("box");
            box.addDetachListener(e -> box.removeFromParent());
            box.addDetachListener(e -> Results.probe(run, "box", e, ui));
            area.add(box);
        }
        case PLAIN -> {
            area.add(probed(new Div(probed(new Span("inner"), "inner", ui)),
                    "box", ui));
            ui.addDetachListener(e -> Results.probe(run, "ui", e, ui));
        }
        case DIALOG_CLOSED_BY_USER -> {
            Dialog dialog = probedDialog(ui);
            dialog.add(button("close", dialog::close));
            openDialog(dialog, false);
        }
        case MOVED_TO_LIVE_PARENT -> {
            Div box = probed(new Div("moved"), "box", ui);
            box.setId("moved");
            box.addAttachListener((AttachEvent e) -> Results.probe(run,
                    "box attach", e, ui));
            Div remover = new Div();
            remover.addDetachListener(e -> {
                box.removeFromParent();
                live.add(box);
            });
            area.add(box, remover);
        }
        case STORED_EVENTS -> {
            Div box = new Div("box");
            AttachEvent[] attach = new AttachEvent[1];
            DetachEvent[] detach = new DetachEvent[1];
            box.addAttachListener(e -> attach[0] = e);
            box.addDetachListener(e -> detach[0] = e);
            area.add(box);
            live.add(button("read", () -> {
                Results.probe(run, "stored attach", attach[0], ui);
                Results.probe(run, "stored detach", detach[0], ui);
            }));
        }
        }
        Span ready = new Span("ready");
        ready.setId("ready");
        live.add(ready);
    }

    private Dialog probedDialog(UI ui) {
        return probed(new Dialog(probed(new Span("inner"), "inner", ui)),
                "dialog", ui);
    }

    private static void openDialog(Dialog dialog, boolean modal) {
        dialog.setModal(modal);
        dialog.open();
    }

    private <C extends Component> C probed(C component, String name, UI ui) {
        ComponentUtil.addListener(component,
                DetachEvent.class, e -> Results.probe(run, name, e, ui));
        return component;
    }

    private static NativeButton button(String id, Runnable action) {
        NativeButton button = new NativeButton(id, e -> action.run());
        button.setId(id);
        return button;
    }
}
