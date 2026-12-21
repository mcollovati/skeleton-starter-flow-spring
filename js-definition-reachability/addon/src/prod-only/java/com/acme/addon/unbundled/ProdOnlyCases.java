package com.acme.addon.unbundled;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.vaadin.flow.dom.Element;
import com.vaadin.flow.js.JsSnippets;

/**
 * The cases of the profile prod-only: S15 (vaadin/flow#27884, an import() of
 * an absolute URL) and SN12, SN13 (vaadin/flow#28104, snippets whose JavaScript
 * does not compile). {@link UnbundledCases} adds them when this class exists.
 * <p>
 * Only in a profile: development mode puts every definition into the
 * generated file, and there Vite can not resolve the URL of S15 and fails on
 * the syntax errors of SN12 and SN13.
 */
public final class ProdOnlyCases {

    private ProdOnlyCases() {
    }

    public static void addTo(
            Map<String, BiConsumer<Element, Consumer<String>>> cases) {
        cases.put("s15", (target, result) -> target
                .executeJs(UnbundledUrlImportJs.class).absoluteImport());
        cases.put("sn12", (target, result) -> {
            // The broken value first, so that the check names its interface
            var broken = broken().brokenData();
            var ok = JsSnippets.of(UnbundledSnippets.class).keyWith("ok");
            target.addEventListener("keydown",
                    event -> result.accept("SN12:" + event.getEventData(broken)
                            + "/" + event.getEventData(ok)))
                    .addEventData(broken).addEventData(ok);
        });
        cases.put("sn13a", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .ignore(broken().brokenFunction()));
        cases.put("sn13b", (target, result) -> target
                .executeJs(BundledCallerJs.class)
                .callCatching(broken().brokenFunction()));
    }

    private static UnbundledBrokenSnippets broken() {
        return JsSnippets.of(UnbundledBrokenSnippets.class);
    }
}
