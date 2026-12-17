package com.acme.addon.unbundled;

import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import com.vaadin.flow.dom.Element;

/**
 * The cases of the profile requires-bundle. {@link UnbundledCases} adds them
 * when this class exists.
 */
public final class RequiresBundleCases {

    private RequiresBundleCases() {
    }

    public static void addTo(
            Map<String, BiConsumer<Element, Consumer<String>>> cases) {
        cases.put("r1", (target, result) -> target
                .executeJs(UnbundledRequiresBundleJs.class).mark());
    }
}
