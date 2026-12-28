package org.vaadin.example.initializers;

import java.util.ArrayList;
import java.util.List;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.Command;
import com.vaadin.flow.shared.Registration;

/**
 * The order of {@code Element.addJsInitializer(JsFunction)} and the other calls
 * of the element (vaadin/flow#27792). O1-O21 have the numbers of the cases in
 * the branch demo/js-initializer-27771, O22 and later are new. The labels
 * SECRET-* are markers: InitializerOrderIT looks for them in the responses.
 */
@com.vaadin.flow.server.auth.AnonymousAllowed @Route("initializer-order")
public class InitializerOrderView extends Div {

    private static final ProbeSnippets JS = ProbeBox.JS;

    /** Adds one initializer in the constructor and one on each attach. */
    private static class AttachProbe extends Div {
        AttachProbe() {
            getElement().addJsInitializer(JS.install("constructor"));
        }

        @Override
        protected void onAttach(AttachEvent event) {
            Registration registration = getElement()
                    .addJsInitializer(JS.install("on-attach"));
            addDetachListener(detach -> {
                detach.unregisterListener();
                registration.remove();
            });
        }
    }

    public InitializerOrderView() {
        setId("initializer-order");
        Pre log = new Pre();
        log.setId("init-log");
        log.getStyle().set("position", "fixed").set("right", "1em")
                .set("bottom", "1em").set("width", "22em")
                .set("max-height", "60vh").set("overflow", "auto")
                .set("background", "white").set("border", "1px solid gray");
        getStyle().set("padding-right", "25em");
        add(new Paragraph("The box at the bottom right shows each step in the"
                + " browser. init:<label> is a run of an initializer,"
                + " cleanup:<label> its cleanup. call:<label> is an element"
                + " call and page:<label> a page call; ok or missing says"
                + " whether it found what the initializer installs."), log);
        lifecycle();
        newElement();
        existingElement();
        results();
        arguments();
        severalInitializers();
        twoInitializers();
    }

    private void lifecycle() {
        section("O1. Runs on attach", "on load: init:basic",
                ProbeBox.installed("basic"));

        ProbeBox hidden = ProbeBox.installed("SECRET-HIDDEN").call();
        hidden.setVisible(false);
        section("O2. Hidden from the start", "nothing is sent. Show: init, call ok",
                hidden, button("o2-show", "Show", () -> hidden.setVisible(true)));

        ProbeBox reattach = ProbeBox.installed("reattach");
        Div holder3 = new Div(reattach);
        section("O3. Detach, attach later", "Remove: cleanup. Add: init", holder3,
                button("o3-remove", "Remove", () -> holder3.remove(reattach)),
                button("o3-add", "Add", () -> holder3.add(reattach)));

        ProbeBox move = ProbeBox.installed("move");
        Div left = new Div(move);
        Div right = new Div();
        right.setId("o4-right");
        section("O4. Move in one round trip", "Move: nothing new", left, right,
                button("o4-move", "Move", () -> right.add(move)));

        ProbeBox unregistered = ProbeBox.installed("unregistered");
        Div holder7 = new Div(unregistered);
        section("O7. Remove the registration",
                "Remove initializer: cleanup. Remove, Add: nothing new", holder7,
                button("o7-unregister", "Remove initializer",
                        unregistered::removeInitializer),
                button("o7-remove", "Remove",
                        () -> holder7.remove(unregistered)),
                button("o7-add", "Add", () -> holder7.add(unregistered)));

        ProbeBox child = ProbeBox.installed("SECRET-PARENT").call();
        Div parent = new Div(child);
        parent.setVisible(false);
        section("O19. Hidden parent", "nothing is sent. Show: init, call ok",
                parent,
                button("o19-show", "Show", () -> parent.setVisible(true)));
    }

    private void newElement() {
        ProbeBox held = ProbeBox.installed("held");
        Div holder5 = new Div(held);
        section("O5. Call, then detach; attach later (#27792)",
                "Call and remove: cleanup. Add: init, call ok", holder5,
                button("o5-call-remove", "Call and remove", () -> {
                    held.call();
                    holder5.remove(held);
                }), button("o5-add", "Add", () -> holder5.add(held)));

        Div holder6 = new Div();
        section("O6. Call before addJsInitializer (#27792)",
                "Add: init, call ok", holder6,
                button("o6-add", "Add", () -> holder6.add(new ProbeBox("early")
                        .call().init(JS.install("early")))));

        ProbeBox hiddenEarly = new ProbeBox("hidden-early").call()
                .init(JS.install("hidden-early"));
        hiddenEarly.setVisible(false);
        section("O6b. As O6, hidden from the start (#27792)",
                "Show: init, call ok", hiddenEarly, button("o6b-show", "Show",
                        () -> hiddenEarly.setVisible(true)));

        Div holder11 = new Div();
        section("O11. Page calls with the element",
                "After: init, page ok. Before (#27792): init, page ok."
                        + " @OptionalElement: page missing, init",
                holder11, button("o11-after", "After", () -> {
                    ProbeBox probe = ProbeBox.installed("page-after");
                    holder11.add(probe);
                    pageCalls().call(probe.getElement(), "page-after");
                }), button("o11-before", "Before", () -> {
                    ProbeBox probe = new ProbeBox("page-before");
                    holder11.add(probe);
                    pageCalls().call(probe.getElement(), "page-before");
                    probe.init(JS.install("page-before"));
                }), button("o11-optional", "@OptionalElement", () -> {
                    ProbeBox probe = ProbeBox.installed("page-optional");
                    holder11.add(probe);
                    pageCalls().callOptional(probe.getElement(),
                            "page-optional");
                }));

        Div holder23 = new Div();
        section("O23. Call of another element in between (#27792)",
                "Add: init:child, call:child:ok, call:parent:missing", holder23,
                button("o23-add", "Add", () -> {
                    ProbeBox parent = new ProbeBox("parent");
                    ProbeBox child = new ProbeBox("child");
                    holder23.add(parent);
                    parent.add(child);
                    child.call();
                    parent.call();
                    child.init(JS.install("child"));
                }));
    }

    private void existingElement() {
        ProbeBox replaced = ProbeBox.installed("replaced");
        section("O13. Call, then replace the initializer",
                "Replace: call ok, cleanup:replaced, init:replacement", replaced,
                button("o13-replace", "Replace", () -> {
                    replaced.call();
                    replaced.removeInitializer();
                    replaced.init(JS.install("replacement"));
                }));

        ProbeBox removed = ProbeBox.installed("removed");
        section("O14. Call, then remove the initializer",
                "Call and remove: call ok, cleanup", removed,
                button("o14-remove", "Call and remove", () -> {
                    removed.call();
                    removed.removeInitializer();
                }));

        LabelBox label = new LabelBox("%", 40);
        label.setId("o15-label");
        section("O15. A component that replaces its initializer",
                "40 %. Units: 40 units. Raise: 50 units", label,
                button("o15-units", "Units", () -> label.setUnit("units")),
                button("o15-raise", "Raise",
                        () -> label.setValue(label.getValue() + 10)));

        ProbeBox replacedFirst = ProbeBox.installed("old");
        section("O17. Replace the initializer, then call",
                "Replace: cleanup:old, init:new, call ok", replacedFirst,
                button("o17-replace", "Replace", () -> {
                    replacedFirst.removeInitializer();
                    replacedFirst.init(JS.install("new"));
                    replacedFirst.call("new");
                }));
    }

    private void results() {
        Div holder = new Div();
        section("O9, O10. Not a cleanup function",
                "init, and an error in the browser console", holder,
                button("o9-add", "Promise", () -> holder.add(new ProbeBox(
                        "promise").init(JS.returnsPromise("promise")))),
                button("o10-add", "Number", () -> holder.add(new ProbeBox(
                        "number").init(JS.returnsNumber("number")))));

        ProbeBox throwing = new ProbeBox("throws").init(JS.throwing("throws"));
        Div holder21 = new Div();
        section("O21. An initializer that throws",
                "Add and call: init, call missing. Unregister and call: call"
                        + " missing",
                holder21, button("o21-add", "Add and call", () -> {
                    holder21.add(throwing);
                    throwing.call();
                }), button("o21-remove", "Remove",
                        () -> holder21.remove(throwing)),
                button("o21-unregister", "Unregister and call", () -> {
                    throwing.removeInitializer();
                    throwing.call();
                }));
    }

    private void arguments() {
        List<String> data = new ArrayList<>(List.of("public"));
        ProbeBox mutable = new ProbeBox("mutable")
                .init(JS.installWithData("mutable", data));
        Div holder18 = new Div(mutable);
        section("O18. List argument changed later",
                "Change: nothing is sent. Remove: cleanup. Add: init", holder18,
                button("o18-change", "Change", () -> data.add("SECRET-ADDED")),
                button("o18-remove", "Remove", () -> holder18.remove(mutable)),
                button("o18-add", "Add", () -> holder18.add(mutable)));

        Div visible = new Div("visible other");
        Div hidden = new Div("SECRET-OTHER");
        hidden.setVisible(false);
        Div detached = new Div("detached other");
        Div holder20 = new Div(visible, hidden);
        section("O20. Another element as an argument",
                "Visible and hidden: init with the element connected, call ok;"
                        + " nothing of the hidden element is sent. Detached:"
                        + " init with null, call ok",
                holder20, otherButton("o20-visible", visible, holder20),
                otherButton("o20-hidden", hidden, holder20),
                button("o20-show", "Show other",
                        () -> hidden.setVisible(true)),
                otherButton("o20-detached", detached, holder20),
                button("o20-attach", "Attach other",
                        () -> holder20.add(detached)));
    }

    private static NativeButton otherButton(String id, Div other,
            Div holder) {
        return button(id, id, () -> holder.add(new ProbeBox(id)
                .init(JS.installWithOther(id, other.getElement())).call()));
    }

    private void severalInitializers() {
        AttachProbe probe = new AttachProbe();
        Div holder22 = new Div();
        section("O22. Initializers of the constructor and of onAttach",
                "Add, and Add again after Remove: init:constructor,"
                        + " init:on-attach",
                holder22,
                button("o22-add", "Add", () -> holder22.add(probe)),
                button("o22-remove", "Remove", () -> holder22.remove(probe)));

        Div holder24 = new Div();
        section("O24. Calls between two initializers (#27792)",
                "Add: init:first, init:second, then the calls", holder24,
                button("o24-add", "Add", () -> holder24.add(new ProbeBox("two")
                        .call("a").init(JS.install("first")).call("b")
                        .init(JS.install("second")).call("c"))));
    }

    // https://github.com/vaadin/flow/pull/27792#issuecomment-7553847876
    private void twoInitializers() {
        TwoInitializers o25 = new TwoInitializers("o25");
        section("O25. Replace A, call that uses B, remove B",
                "Run: cleanup:A, init:A2, call finds B, cleanup:B. Call A: A2",
                o25, button("o25-run", "Run", () -> {
                    o25.replaceA();
                    o25.call("b");
                    o25.removeB();
                }), button("o25-call-a", "Call A", () -> o25.call("a")));

        TwoInitializers o26 = new TwoInitializers("o26");
        section("O26. Call that uses B, remove B, replace A",
                "Run: call finds B, cleanup:B, cleanup:A, init:A2", o26,
                button("o26-run", "Run", () -> {
                    o26.call("b");
                    o26.removeB();
                    o26.replaceA();
                }));

        TwoInitializers o27 = new TwoInitializers("o27");
        Div holder27 = new Div(o27);
        section("O27. As O25, then detach; attach later",
                "Run: both cleanups. Add: init:A2, then the call, which does"
                        + " not find B, since B was removed",
                holder27, button("o27-run", "Run", () -> {
                    o27.replaceA();
                    o27.call("b");
                    o27.removeB();
                    holder27.remove(o27);
                }), button("o27-add", "Add", () -> holder27.add(o27)));

        ProbeBox o28 = new ProbeBox("late");
        section("O28. Call, then the first initializer, on an existing element",
                "Run: call missing, init (the order of the Java calls)", o28,
                button("o28-run", "Run",
                        () -> o28.call().init(JS.install("late"))));
    }

    private static PageProbeJs pageCalls() {
        return UI.getCurrent().getPage().executeJs(PageProbeJs.class);
    }

    private static NativeButton button(String id, String text,
            Command action) {
        NativeButton button = new NativeButton(text, e -> action.execute());
        button.setId(id);
        return button;
    }

    private void section(String title, String expected,
            Component... content) {
        add(new H4(title), new Paragraph("Expected: " + expected),
                new Div(content));
    }
}
