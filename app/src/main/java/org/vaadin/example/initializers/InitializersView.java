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
import com.vaadin.flow.component.html.Pre;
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
        add(new Paragraph("Each case installs a probe connector with"
                + " Element.addJsInitializer(ProbeConnector.class, ...). The"
                + " box at the bottom right shows what happens in the browser,"
                + " one line per step: init:<label>:module is a run of the"
                + " initializer (module: \"this\" is the module),"
                + " call:<label>:ok or :missing is an element call that found"
                + " the connector or not, cleanup:<label> is a cleanup, and"
                + " page:<label> is a page call. Click Clear to start a case"
                + " with an empty box."));
        logBox();
        // Keep the cases out from under the log box
        getStyle().set("padding-right", "25em");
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

    private void section(String title, String expectation, String browser,
            Component... content) {
        add(new H4(title), note("Expected: " + expectation),
                note("In the browser: " + browser),
                row(content));
    }

    private static HorizontalLayout row(Component... content) {
        HorizontalLayout row = new HorizontalLayout(content);
        row.setWrap(true);
        return row;
    }

    private static Paragraph note(String text) {
        Paragraph note = new Paragraph(text);
        note.getStyle().set("margin", "0").set("font-size", "0.9em")
                .set("color", "var(--lumo-secondary-text-color)");
        return note;
    }

    // The probe module (initializer-probe.js) writes the log into the box
    private void logBox() {
        Pre log = new Pre();
        log.setId("init-log");
        log.getStyle().set("margin", "0").set("max-height", "40vh")
                .set("overflow", "auto").set("font-size", "0.8em");
        NativeButton clear = new NativeButton("Clear");
        clear.setId("init-log-clear");
        Div box = new Div(clear, log);
        box.getStyle().set("position", "fixed").set("right", "1em")
                .set("bottom", "1em").set("width", "22em")
                .set("padding", "0.5em").set("z-index", "10")
                .set("background", "var(--lumo-base-color, white)")
                .set("border", "1px solid var(--lumo-contrast-30pct, gray)")
                .set("border-radius", "4px");
        add(box);
    }

    // 1: runs when attached, with the module as this
    private void basic() {
        section("1. Runs on attach",
                "the initializer runs when the element is attached, with the module as this.",
                "on page load, the box shows init:basic:module.", new ProbeBox("basic", Kind.INSTALL));
    }

    // 2: hidden from the start, with an element call: nothing is sent
    private void hidden() {
        ProbeBox probe = new ProbeBox("SECRET-HIDDEN", Kind.INSTALL);
        probe.call();
        probe.setVisible(false);
        section("2. Hidden from the start",
                "nothing is sent while the element is hidden; when shown, the initializer runs, then the element call.",
                "click Show: the probe appears with its secret label, and the box shows init:<label>:module, then call:<label>:ok. Before that, the label is not in the page or in any server response (network tab).", box("hidden-box", probe),
                button("hidden-show", "Show", () -> probe.setVisible(true)));
    }

    // 3: detach and attach in two round trips: cleanup, then a new run
    private void reattach() {
        ProbeBox probe = new ProbeBox("reattach", Kind.INSTALL);
        Div holder = box("reattach-box", probe);
        section("3. Detach, attach later",
                "removing the element runs the cleanup; adding it in a later round trip runs the initializer again.",
                "click Remove: cleanup:reattach. Then click Add: init:reattach:module.", holder,
                button("reattach-remove", "Remove", () -> holder.remove(probe)),
                button("reattach-add", "Add", () -> holder.add(probe)));
    }

    // 4: move in one round trip: no cleanup, no new run
    private void move() {
        ProbeBox probe = new ProbeBox("move", Kind.INSTALL);
        Div left = box("move-left", probe);
        Div right = box("move-right");
        section("4. Move in one round trip",
                "a move in one round trip keeps the DOM element: no cleanup and no new run.",
                "click Move: the probe moves to the right box, and the box shows nothing new.", left, right,
                button("move-move", "Move", () -> right.add(probe)));
    }

    // 5 (#27792): an element call, then a detach in the same round trip;
    // attached later, the new run must come before the held call
    private void heldCall() {
        ProbeBox probe = new ProbeBox("held", Kind.INSTALL);
        Div holder = box("held-box", probe);
        section("5. Call, then detach; attach later",
                "after a call and a detach in one round trip, attaching later runs the initializer before the held call (#27792).",
                "click Call and remove: cleanup:held, and the call is held. Then click Add: init:held:module, then call:held:ok.", holder,
                button("held-call-remove", "Call and remove", () -> {
                    probe.call();
                    holder.remove(probe);
                }), button("held-add", "Add", () -> holder.add(probe)));
    }

    // 6: an element call made before the initializer is added runs first
    private void callBeforeInitializer() {
        Div holder = box("early-box");
        section("6. Element call before addJsInitializer",
                "an element call made before addJsInitializer still runs after the initializer (#27792).",
                "click Create and add: init:early:module, then call:early:ok.", holder,
                button("early-add", "Create and add",
                        () -> holder.add(new ProbeBox("early", Kind.INSTALL,
                                true))));
    }

    // 7: removing the registration runs the cleanup, and no new run follows
    private void removeRegistration() {
        ProbeBox probe = new ProbeBox("unregistered", Kind.INSTALL);
        Div holder = box("unregistered-box", probe);
        section("7. Remove the registration",
                "removing the registration runs the cleanup, and detach and attach run nothing.",
                "click Remove initializer: cleanup:unregistered. Then click Remove and Add: nothing new.", holder,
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
        section("8. Consumer rules",
                "no call, two calls, a call after the initializer returned and then() are refused with an exception.",
                "click Try: the four lines show the exception for each refused use.", box("misuse-box", none, two, kept, result),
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
        section("13. Call, then replace the initializer",
                "a call, then a replaced initializer in one round trip: the old cleanup, the new run, then the call.",
                "click Call and replace: cleanup:replaced, init:replacement:module, then call:replaced:ok.", box("replace-box", probe),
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
                "a call, then a removed registration in one round trip: the call still finds the connector, then the cleanup runs.",
                "click Call and remove: call:removed-after-call:ok, then cleanup:removed-after-call.",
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
        section("15. Gauge: new label formatter",
                "a new label formatter on an attached gauge replaces the initializer, and the label uses the new format.",
                "the gauge label shows 40 %. Click Units: 40 units. Then click Raise: 50 units, with no error in the browser console.", gauge,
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
        section("16. Async module function",
                "the element call made with the initializer finds the connector. Today it runs before the async function has installed it (gap).",
                "click Add and call: today call:async:missing, and about one second later init:async:module.", holder,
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
        section("17. Replace while the old call is pending",
                "the new connector stays, and the call made with the replace finds it. Today the call runs before the new initializer (gap, documented).",
                "click Add, then Replace within one second: today call:pending:missing; about one second later init:pending:module, cleanup:pending, init:pending-new:module. Then click Call: call:pending:ok.", holder,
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
        section("18. Mutable argument",
                "nothing is sent when the list changes; the next run sends the current content of the list, as the Javadoc says.",
                "click Change the list: nothing new, and nothing is sent. Then click Remove and Add: cleanup:mutable, then init:mutable:data=public|SECRET-ADDED.", holder,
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
        section("19. Hidden parent",
                "nothing is sent while the parent is hidden; when it is shown, the initializer runs, then the element call.",
                "click Show: the probe appears with its secret label, and the box shows init:<label>:module, then call:<label>:ok. Before that, the label is not in the page or in any server response.", parent, button("parent-show", "Show",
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
        section("20. Another element as an argument",
                "visible other element: the initializer, then the call. Hidden: the call should wait for the initializer, but today it runs first (gap). Detached: the initializer gets null and does not run again when the element is attached.",
                "Add (other visible): init:other-visible:other=connected, then call:other-visible:ok. Add (other hidden): today call:other-hidden:missing; then Show other: init:other-hidden:other=connected. Add (other detached): init:other-detached:other=null, then call:other-detached:ok; then Attach other: nothing new.", visibleHolder,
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
        section("21. Module function that throws",
                "the error is logged as an addJsInitializer error, the element call still runs, and removing the registration logs nothing.",
                "click Add and call: init:throws:throws, call:throws:missing, and an addJsInitializer error in the browser console. Remove, then Add and call again: the same. Remove initializer and call: only call:throws:missing, and no error.", holder,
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
        section("9. Cleanup from a promise",
                "a cleanup that arrives as a promise after the element was removed is called as soon as it arrives.",
                "click Add, then Remove within one second: init:late:module, and about one second later cleanup:late.", holder,
                button("late-add", "Add", () -> {
                    probe[0] = new ProbeBox("late", Kind.LATER);
                    holder.add(probe[0]);
                }), button("late-remove", "Remove",
                        () -> holder.remove(probe[0])));
    }

    // 10: the call returns something that is not a cleanup
    private void badCleanup() {
        Div holder = box("bad-box");
        section("10. Not a cleanup",
                "a result that is not a function, null or undefined is logged as an error in the browser console.",
                "click Add: init:bad:bad, and an error in the browser console (in production mode, only with localStorage['vaadin.browserLog'] = 'true').", holder, button("bad-add", "Add",
                () -> holder.add(new ProbeBox("bad", Kind.BAD))));
    }

    // 11: a page call made after the initializer, in the same round trip
    private void pageCall() {
        Div holder = box("page-box");
        section("11. Page call after the initializer",
                "information only: a page call that takes the element runs before the initializer until #27769.",
                "click Add and call: page:page:missing, then init:page:module.", holder,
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
        section("12. Module of a view not shown yet",
                "the module is loaded and the initializer runs; an element call made after it may run first, since no view reached the module (needs @Uses).",
                "click Add: a warning in the browser console that Frontend/lazy-probe.js is loaded for a call; the box shows call:lazy:missing, then init:lazy:module.", holder,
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
