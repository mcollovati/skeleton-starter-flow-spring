package org.vaadin.example.initializers;

import com.acme.widgets.Gauge;
import org.vaadin.example.GaugeFormats;
import org.vaadin.example.MainLayout;
import org.vaadin.example.initializers.ProbeBox.Kind;

import java.util.ArrayList;
import java.util.List;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.shared.Registration;

/**
 * Checks of vaadin/flow#27771: a call of a module function as the JavaScript
 * initializer of an element (#27793), and a re-run initializer that runs
 * before the calls held for its element (#27792). Each step in the browser is
 * written to window.__initLog. The label SECRET-HIDDEN is a marker: the check
 * script looks for it in the server responses.
 */
@Route(value = "initializers", layout = MainLayout.class)
@AnonymousAllowed
@PageTitle("Initializers")
public class InitializersView extends VerticalLayout {

    public InitializersView() {
        add(new H2("Module calls as JS initializers (vaadin/flow#27771)"));
        basic();
        hidden();
        reattach();
        move();
        heldCall();
        callBeforeInitializer();
        removeRegistration();
        misuse();
        lateCleanup();
        badCleanup();
        pageCall();
        lazyModule();
        replaceInitializer();
        callThenRemove();
        gaugeFormatter();
        asyncInstall();
        replaceWhilePending();
        mutableArgument();
        hiddenParent();
        otherElement();
        throwingInitializer();
        add(new Paragraph("End of checks"));
    }

    private static NativeButton button(String id, String text,
            Runnable action) {
        NativeButton button = new NativeButton(text, e -> action.run());
        button.setId(id);
        return button;
    }

    private static Div box(String id, Component... content) {
        Div box = new Div(content);
        box.setId(id);
        return box;
    }

    private void section(String title, Component... content) {
        add(new H4(title), new HorizontalLayout(content));
    }

    // 1: runs when attached, with the module as this
    private void basic() {
        section("1. Runs on attach", new ProbeBox("basic", Kind.INSTALL));
    }

    // 2: hidden from the start, with an element call: nothing is sent
    private void hidden() {
        ProbeBox probe = new ProbeBox("SECRET-HIDDEN", Kind.INSTALL);
        probe.call();
        probe.setVisible(false);
        section("2. Hidden from the start", box("hidden-box", probe),
                button("hidden-show", "Show", () -> probe.setVisible(true)));
    }

    // 3: detach and attach in two round trips: cleanup, then a new run
    private void reattach() {
        ProbeBox probe = new ProbeBox("reattach", Kind.INSTALL);
        Div holder = box("reattach-box", probe);
        section("3. Detach, attach later", holder,
                button("reattach-remove", "Remove", () -> holder.remove(probe)),
                button("reattach-add", "Add", () -> holder.add(probe)));
    }

    // 4: move in one round trip: no cleanup, no new run
    private void move() {
        ProbeBox probe = new ProbeBox("move", Kind.INSTALL);
        Div left = box("move-left", probe);
        Div right = box("move-right");
        section("4. Move in one round trip", left, right,
                button("move-move", "Move", () -> right.add(probe)));
    }

    // 5 (#27792): an element call, then a detach in the same round trip;
    // attached later, the new run must come before the held call
    private void heldCall() {
        ProbeBox probe = new ProbeBox("held", Kind.INSTALL);
        Div holder = box("held-box", probe);
        section("5. Call, then detach; attach later", holder,
                button("held-call-remove", "Call and remove", () -> {
                    probe.call();
                    holder.remove(probe);
                }), button("held-add", "Add", () -> holder.add(probe)));
    }

    // 6: an element call made before the initializer is added runs first
    private void callBeforeInitializer() {
        Div holder = box("early-box");
        section("6. Element call before addJsInitializer", holder,
                button("early-add", "Create and add",
                        () -> holder.add(new ProbeBox("early", Kind.INSTALL,
                                true))));
    }

    // 7: removing the registration runs the cleanup, and no new run follows
    private void removeRegistration() {
        ProbeBox probe = new ProbeBox("unregistered", Kind.INSTALL);
        Div holder = box("unregistered-box", probe);
        section("7. Remove the registration", holder,
                button("unregistered-remove-initializer", "Remove initializer",
                        probe::removeInitializer),
                button("unregistered-remove", "Remove",
                        () -> holder.remove(probe)),
                button("unregistered-add", "Add", () -> holder.add(probe)));
    }

    // 8: the rules of the consumer
    private void misuse() {
        Span none = new Span("-");
        none.setId("misuse-none");
        Span two = new Span("-");
        two.setId("misuse-two");
        Span kept = new Span("-");
        kept.setId("misuse-kept");
        Span result = new Span("-");
        result.setId("misuse-result");
        section("8. Consumer rules", box("misuse-box", none, two, kept, result),
                button("misuse-try", "Try", () -> {
                    Element element = new Div().getElement();
                    none.setText("no call: " + attempt(() -> element
                            .addJsInitializer(ProbeConnector.class, (c, e) -> {
                            })));
                    two.setText("two calls: " + attempt(() -> element
                            .addJsInitializer(ProbeConnector.class, (c, e) -> {
                                c.install(element, "two-a");
                                c.install(element, "two-b");
                            })));
                    ProbeConnector[] keptInstance = new ProbeConnector[1];
                    element.addJsInitializer(ProbeConnector.class, (c, e) -> {
                        keptInstance[0] = c;
                        c.install(element, "kept");
                    });
                    kept.setText("call later: " + attempt(
                            () -> keptInstance[0].install(element, "later")));
                    result.setText("then(): " + attempt(() -> element
                            .addJsInitializer(ProbeResultConnector.class,
                                    (c, e) -> c.installWithResult(e)
                                            .then(v -> {
                                            }))));
                }));
    }

    // 13: an element call, then the initializer is replaced, in one round
    // trip: the old cleanup, then the new initializer, then the call
    private void replaceInitializer() {
        ProbeBox probe = new ProbeBox("replaced", Kind.INSTALL);
        section("13. Call, then replace the initializer", box("replace-box", probe),
                button("replace-replace", "Call and replace", () -> {
                    probe.call();
                    probe.replaceInitializer("replacement");
                }));
    }

    // 14: an element call, then the registration is removed, in one round
    // trip: the call still finds the connector, then the cleanup runs
    private void callThenRemove() {
        ProbeBox probe = new ProbeBox("removed-after-call", Kind.INSTALL);
        section("14. Call, then remove the initializer",
                box("call-remove-box", probe),
                button("call-remove", "Call and remove", () -> {
                    probe.call();
                    probe.removeInitializer();
                }));
    }

    // 15: the in-house gauge replaces its initializer when its label
    // formatter changes on an attached gauge
    private void gaugeFormatter() {
        Gauge gauge = new Gauge();
        gauge.setId("formatter-gauge");
        gauge.setWidth("200px");
        gauge.setLabelFormatter(JsSnippets.of(GaugeFormats.class).percent());
        gauge.setValue(40);
        section("15. Gauge: new label formatter", gauge,
                button("formatter-units", "Units",
                        () -> gauge.setLabelFormatter(
                                JsSnippets.of(GaugeFormats.class).units())),
                button("formatter-raise", "Raise",
                        () -> gauge.setValue(gauge.getValue() + 10)));
    }

    // 16: an async module function installs the connector after an await;
    // an element call in the same round trip does not wait for it
    private void asyncInstall() {
        Div holder = box("async-box");
        section("16. Async module function", holder,
                button("async-add", "Add and call", () -> {
                    ProbeBox probe = new ProbeBox("async", Kind.LATER);
                    holder.add(probe);
                    probe.call();
                }));
    }

    // 17: the initializer is replaced while the promise of the old one has
    // not resolved yet (it resolves after one second)
    private void replaceWhilePending() {
        Div holder = box("pending-box");
        ProbeBox[] probe = new ProbeBox[1];
        section("17. Replace while the old call is pending", holder,
                button("pending-add", "Add", () -> {
                    probe[0] = new ProbeBox("pending", Kind.LATER);
                    holder.add(probe[0]);
                }), button("pending-replace", "Replace", () -> {
                    probe[0].replaceInitializer("pending-new");
                    probe[0].call();
                }), button("pending-call", "Call", () -> probe[0].call()));
    }

    // 18: a mutable argument changed after the initializer was added; the
    // re-run after a detach and attach sends its current content
    private void mutableArgument() {
        List<String> data = new ArrayList<>(List.of("public"));
        Div probe = new Div("mutable");
        probe.getElement().addJsInitializer(ProbeConnector.class,
                (connector, element) -> connector.installWithData(element,
                        "mutable", data));
        Div holder = box("mutable-box", probe);
        section("18. Mutable argument", holder,
                button("mutable-change", "Change the list",
                        () -> data.add("SECRET-ADDED")),
                button("mutable-remove", "Remove", () -> holder.remove(probe)),
                button("mutable-add", "Add", () -> holder.add(probe)));
    }

    // 19: the parent is hidden from the start, the element itself is visible
    private void hiddenParent() {
        ProbeBox probe = new ProbeBox("SECRET-PARENT", Kind.INSTALL);
        probe.call();
        Div parent = box("parent-box", probe);
        parent.setVisible(false);
        section("19. Hidden parent", parent, button("parent-show", "Show",
                () -> parent.setVisible(true)));
    }

    // A box whose initializer gets another element as an argument, followed
    // by an element call that needs the connector
    private static Div probeWithOther(String label, Element other) {
        Div probe = new Div(label);
        probe.getElement().addJsInitializer(ProbeConnector.class,
                (connector, element) -> connector.installWith(element, label,
                        other));
        return probe;
    }

    private static void callProbe(Div probe, String label) {
        probe.getElement().executeJs(ProbeJs.class).call(label);
    }

    // 20: the initializer gets another element as an argument: visible (the
    // control), hidden from the start, or not attached yet
    private void otherElement() {
        Div visibleOther = new Div("other-a");
        Div visibleHolder = box("other-visible-box", visibleOther);
        Div hiddenOther = new Div("SECRET-OTHER");
        hiddenOther.setVisible(false);
        Div hiddenHolder = box("other-hidden-box", hiddenOther);
        Div detachedOther = new Div("other-c");
        Div detachedHolder = box("other-detached-box");
        section("20. Another element as an argument", visibleHolder,
                button("other-visible-add", "Add (other visible)", () -> {
                    Div probe = probeWithOther("other-visible",
                            visibleOther.getElement());
                    visibleHolder.add(probe);
                    callProbe(probe, "other-visible");
                }), hiddenHolder,
                button("other-hidden-add", "Add (other hidden)", () -> {
                    Div probe = probeWithOther("other-hidden",
                            hiddenOther.getElement());
                    hiddenHolder.add(probe);
                    callProbe(probe, "other-hidden");
                }), button("other-hidden-show", "Show other",
                        () -> hiddenOther.setVisible(true)),
                detachedHolder,
                button("other-detached-add", "Add (other detached)", () -> {
                    Div probe = probeWithOther("other-detached",
                            detachedOther.getElement());
                    detachedHolder.add(probe);
                    callProbe(probe, "other-detached");
                }), button("other-detached-attach", "Attach other",
                        () -> detachedHolder.add(detachedOther)));
    }

    // 21: the module function throws before it returns
    private void throwingInitializer() {
        Div probe = new Div("throws");
        Div holder = box("throws-box");
        Registration[] registration = new Registration[1];
        section("21. Module function that throws", holder,
                button("throws-add", "Add and call", () -> {
                    registration[0] = probe.getElement().addJsInitializer(
                            ProbeConnector.class,
                            (connector, element) -> connector
                                    .installThrows(element, "throws"));
                    holder.add(probe);
                    callProbe(probe, "throws");
                }), button("throws-remove", "Remove", () -> holder.remove(probe)),
                button("throws-readd", "Add and call again", () -> {
                    holder.add(probe);
                    callProbe(probe, "throws");
                }), button("throws-unregister", "Remove initializer and call",
                        () -> {
                            registration[0].remove();
                            callProbe(probe, "throws");
                        }));
    }

    private static String attempt(Runnable action) {
        try {
            action.run();
            return "accepted";
        } catch (RuntimeException e) {
            return e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    // 9: the cleanup arrives later, as a promise; removed before it arrives
    private void lateCleanup() {
        Div holder = box("late-box");
        ProbeBox[] probe = new ProbeBox[1];
        section("9. Cleanup from a promise", holder,
                button("late-add", "Add", () -> {
                    probe[0] = new ProbeBox("late", Kind.LATER);
                    holder.add(probe[0]);
                }), button("late-remove", "Remove",
                        () -> holder.remove(probe[0])));
    }

    // 10: the call returns something that is not a cleanup
    private void badCleanup() {
        Div holder = box("bad-box");
        section("10. Not a cleanup", holder, button("bad-add", "Add",
                () -> holder.add(new ProbeBox("bad", Kind.BAD))));
    }

    // 11: a page call made after the initializer, in the same round trip
    private void pageCall() {
        Div holder = box("page-box");
        section("11. Page call after the initializer", holder,
                button("page-add", "Add and call", () -> {
                    ProbeBox probe = new ProbeBox("page", Kind.INSTALL);
                    holder.add(probe);
                    getUI().get().getPage()
                            .executeModuleJs(ProbeConnector.class)
                            .pageCall(probe.getElement(), "page");
                }));
    }

    // 12: a module that no view shown so far reached
    private void lazyModule() {
        Div holder = box("lazy-box");
        section("12. Module of a view not shown yet", holder,
                button("lazy-add", "Add", () -> {
                    try {
                        holder.add((Component) Class.forName(
                                "org.vaadin.example.initializers.lazy.LazyProbe")
                                .getDeclaredConstructor().newInstance());
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }));
    }

}
