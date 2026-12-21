package com.acme.addon.unbundled;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsSnippets;

/**
 * The calls of the cases of vaadin/flow#27884. The application loads this
 * class only by its name, so the build does not reach it, nor the definitions
 * it uses.
 * <p>
 * Each case gets the target element and a consumer for a text that the server
 * side knows (a result or an error).
 */
public final class UnbundledCases {

    private UnbundledCases() {
    }

    /**
     * Gets the cases by their identifiers, in the order of the view.
     *
     * @return the cases, not {@code null}
     */
    public static Map<String, BiConsumer<Element, Consumer<String>>> cases() {
        Map<String, BiConsumer<Element, Consumer<String>>> cases = new LinkedHashMap<>();
        cases.put("s1", (target, result) -> js(target)
                .setText("it's \"quoted\" </script> ${x} ä"));
        cases.put("s2", (target, result) -> js(target).noArgs());
        cases.put("s3a", (target, result) -> js(target).joined("p", "a", "b"));
        cases.put("s3b", (target, result) -> js(target).joined("p"));
        cases.put("s4", (target, result) -> js(target).twice(21).then(
                value -> result.accept("S4:" + value),
                error -> result.accept("error: " + error)));
        cases.put("s4b", (target, result) -> js(target).info("abc").then(
                info -> result.accept(info.name() + ":" + info.size()),
                error -> result.accept("error: " + error)));
        cases.put("s5", (target, result) -> js(target).awaited().then(
                result::accept, error -> result.accept("error: " + error)));
        cases.put("s6", (target, result) -> js(target).fail("x").then(
                value -> result.accept("no error"),
                error -> result.accept("error: " + error)));
        cases.put("s7", (target, result) -> {
            target.setText("");
            js(target).prepend("S7:", "prepended");
        });
        cases.put("s8a", (target, result) -> {
            Element other = target.getParent().getChild(0);
            js(target).describe(other);
        });
        cases.put("s8b", (target, result) -> js(target).describe(null));
        cases.put("s9", (target, result) -> UI.getCurrent().getPage()
                .executeJs(UnbundledPageJs.class).markThis(target));
        cases.put("s10", (target, result) -> js(target).commented());
        cases.put("s11", (target, result) -> {
            // Twice in one round trip
            js(target).count();
            js(target).count();
        });
        cases.put("s12", (target, result) -> {
            UnbundledChildJs child = target.executeJs(UnbundledChildJs.class);
            child.parentMark("from-parent");
            child.childMark();
        });
        cases.put("s13", (target, result) -> target
                .executeJs(UnbundledTwinJs.class).twin("twin"));
        cases.put("s15b", (target, result) -> target
                .executeJs(UnbundledUrlImportIgnoredJs.class).absoluteImport());
        cases.put("s16", (target, result) -> js(target).relativeImport());

        cases.put("n1", (target, result) -> target
                .executeJs(UnbundledImportJs.class).mark());
        cases.put("n2", (target, result) -> target
                .executeJs(UnbundledImportChildJs.class).plainMark());
        cases.put("n3", (target, result) -> target
                .executeJs(UnbundledContextJs.class).plainMark());

        cases.put("sn1", (target, result) -> target
                .addEventListener("keydown",
                        event -> result.accept("SN1:" + event.getType()))
                .setFilterExpression(snippets().isKey("x")));
        cases.put("sn2", (target, result) -> {
            var data = snippets().keyWith("data");
            target.addEventListener("keydown",
                    event -> result.accept(event.getEventData(data)))
                    .addEventData(data);
        });
        cases.put("sn3", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .callWith(snippets().marker("bundled-call")));
        cases.put("sn4", (target, result) -> js(target)
                .callWith(snippets().marker("unbundled-call")));
        cases.put("sn5", (target, result) -> target
                .addJsInitializer(snippets().initializer("initialized")));
        cases.put("sn6", (target, result) -> addKeyListener(target, result));
        cases.put("sn8", (target, result) -> {
            try {
                StaticSnippetHolder.apply(target, "in-request");
            } catch (Throwable error) {
                // Errors too: an exception in a static initializer becomes
                // an ExceptionInInitializerError, later NoClassDefFoundError
                result.accept("thrown: " + describe(error));
            }
        });
        cases.put("sn9", (target, result) -> {
            initializeOutsideRequest(StaticSnippetHolderOutsideRequest.class
                    .getName());
            StaticSnippetHolderOutsideRequest.apply(target, "outside");
        });

        // vaadin/flow#28104
        cases.put("sn10a", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .callWith(snippets().joined("p", "a", "b")));
        cases.put("sn10b", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .callWith(snippets().joined("p")));
        cases.put("sn10c", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .callWithSeparator(snippets().spread("p", "a", "b")));
        cases.put("sn10d", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .callWithSeparator(snippets().spread("p")));
        cases.put("sn11", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .callWith(snippets().thisValue()));
        // S15, SN12 and SN13 are in the profile prod-only
        addProfileCases(cases);
        return cases;
    }

    // The cases of the profiles requires-bundle (vaadin/flow#27889) and
    // prod-only (vaadin/flow#28104), when the add-on was built with them
    private static void addProfileCases(
            Map<String, BiConsumer<Element, Consumer<String>>> cases) {
        for (String name : new String[] { "RequiresBundleCases",
                "ProdOnlyCases" }) {
            try {
                Class.forName("com.acme.addon.unbundled." + name)
                        .getMethod("addTo", Map.class).invoke(null, cases);
            } catch (ClassNotFoundException e) {
                // Built without the profile
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private static String describe(Throwable error) {
        Throwable cause = error.getCause();
        return error.getClass().getSimpleName() + ": " + error.getMessage()
                + " / cause: " + (cause == null ? "none" : cause.toString());
    }

    // Initializes the class in a new thread, which has no current
    // VaadinService
    private static void initializeOutsideRequest(String className) {
        Thread thread = new Thread(() -> {
            try {
                Class.forName(className, true,
                        UnbundledCases.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        });
        thread.start();
        try {
            thread.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static UnbundledJs js(Element target) {
        return target.executeJs(UnbundledJs.class);
    }

    private static UnbundledSnippets snippets() {
        return JsSnippets.of(UnbundledSnippets.class);
    }

    // SN6 and SN7: the filter only lets the key "u" through, and the event
    // data says which key it was
    private static void addKeyListener(Element target,
            Consumer<String> result) {
        target.getComponent().ifPresent(component -> ComponentUtil.addListener(
                component, UnbundledKeyEvent.class,
                event -> result.accept("SN6:" + event.getData())));
    }
}
