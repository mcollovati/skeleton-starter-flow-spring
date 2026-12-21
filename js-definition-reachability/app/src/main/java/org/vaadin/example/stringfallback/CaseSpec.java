package org.vaadin.example.stringfallback;

import org.vaadin.example.Setup;

import static org.vaadin.example.stringfallback.Expectation.box;
import static org.vaadin.example.stringfallback.Expectation.nothing;
import static org.vaadin.example.stringfallback.Expectation.result;
import static org.vaadin.example.stringfallback.Expectation.thrown;

import java.util.List;
import java.util.function.Function;

/**
 * A case of {@link StringFallbackView}: what it does, where it comes from,
 * and what it is expected to show in a given {@link Setup}. The expectations
 * are those of {@code StringFallbackIT}, which checks them on its own; keep
 * both in step.
 * <p>
 * The texts here are sent to the browser, and the IT looks for JavaScript in
 * the UIDL responses. So they must not contain the markers that the IT looks
 * for, such as {@code 'S1:' + $0}: write no quotes and no JavaScript here.
 *
 * @param id
 *            the id of the row, as in {@code UnbundledCases}
 * @param title
 *            the case name and what it uses
 * @param what
 *            what Run does
 * @param issue
 *            the issue or pull request number in vaadin/flow
 * @param expected
 *            the expectation for a setup
 */
record CaseSpec(String id, String title, String what, int issue,
        Function<Setup, Expectation> expected) {

    private static final int I27884 = 27884;
    private static final int I27889 = 27889;
    private static final int I28104 = 28104;

    /** A call that runs from the bundle or as a string, else throws. */
    private static Function<Setup, Expectation> call(String text,
            String firstMissing) {
        return setup -> setup.works() ? box(text)
                : thrown(firstMissing).withBox("Not run");
    }

    /** Like {@link #call}, with the result shown in the result. */
    private static Function<Setup, Expectation> callResult(String text,
            String firstMissing) {
        return setup -> setup.works() ? result(text) : thrown(firstMissing);
    }

    /** Never bundled: works exactly when the CSP mode allows strings. */
    private static Function<Setup, Expectation> offOnly(String text,
            String definition) {
        return setup -> setup.off() || !setup.productionMode() ? box(text)
                : thrown(definition).withBox("Not run");
    }

    /** Always needs the bundle: never sent as a string. */
    private static Function<Setup, Expectation> needsBundle(String text,
            String definition) {
        return setup -> {
            if (setup.bundled()) {
                return box(text);
            }
            if (setup.refused()) {
                return thrown(definition).withBox("Not run");
            }
            return nothing().also("the server log has an ERROR: "
                    + "com.acme.addon.unbundled." + definition
                    + " declares JavaScript that was not included ...");
        };
    }

    static final List<CaseSpec> ALL = List.of(
            // Calls that can run without the bundle
            new CaseSpec("s1", "S1 string argument",
                    "calls UnbundledJs.setText with a text that has quotes, a"
                            + " script end tag and a template placeholder",
                    I27884, call("S1:it's \"quoted\" </script> ${x} ä",
                            "UnbundledJs")),
            new CaseSpec("s2", "S2 no arguments",
                    "calls a method without arguments", I27884,
                    call("S2:no-args", "UnbundledJs")),
            new CaseSpec("s3a", "S3 varargs with values",
                    "calls joined(p, a, b), a variadic method", I27884,
                    call("S3:p:2:a|b", "UnbundledJs")),
            new CaseSpec("s3b", "S3 varargs without values",
                    "calls joined(p), a variadic method with no varargs",
                    I27884, call("S3:p:0:", "UnbundledJs")),
            new CaseSpec("s4", "S4 JavaScriptResult of Integer",
                    "calls twice(21), the server shows the result", I27884,
                    callResult("S4:42", "UnbundledJs")),
            new CaseSpec("s4b", "S4b JavaScriptResult of a record",
                    "calls info(abc), the server shows name and size",
                    I27884, callResult("S4b:abc:3", "UnbundledJs")),
            new CaseSpec("s5", "S5 await", "calls a method that awaits",
                    I27884, callResult("S5:awaited", "UnbundledJs")),
            new CaseSpec("s6", "S6 JavaScript throws",
                    "calls a method that throws, the server shows the error",
                    I27884,
                    setup -> setup.works()
                            ? new Expectation(
                                    "result shows «error: …S6:failure x»", "",
                                    "^error: .*S6:failure x", "", "")
                            : thrown("UnbundledJs")),
            new CaseSpec("s7", "S7 shorthand method",
                    "empties the box, then calls prepend, which has no"
                            + " JsExpression",
                    I27884,
                    setup -> setup.works() ? box("S7:prepended")
                            : thrown("UnbundledJs").withBox("")),
            new CaseSpec("s8a", "S8 Element argument",
                    "passes the label of this row as an element", I27884,
                    call("S8:s8a-label", "UnbundledJs")),
            new CaseSpec("s8b", "S8 null Element argument",
                    "passes null as the element", I27884,
                    call("S8:null", "UnbundledJs")),
            new CaseSpec("s9", "S9 Page.executeJs(Class)",
                    "a page call shows what this is: null, as in the bundled"
                            + " module",
                    I27884, call("S9:null", "UnbundledPageJs")),
            new CaseSpec("s10", "S10 trailing line comment",
                    "the expression ends with a line comment", I27884,
                    call("S10:commented", "UnbundledJs")),
            new CaseSpec("s11", "S11 two calls in one round trip",
                    "counts twice per Run", I27884,
                    setup -> (setup.works()
                            ? new Expectation(
                                    "box shows «S11:2», «S11:4» after a second"
                                            + " Run",
                                    "^S11:(2|4)$", "", "", "")
                            : thrown("UnbundledJs").withBox("Not run"))),
            new CaseSpec("s12", "S12 sub-interface of a bundled definition",
                    "calls an inherited method (bundled) and an own method",
                    I27884, call("S12:from-parent", "UnbundledChildJs")),
            new CaseSpec("s13", "S13 same JavaScript as a bundled definition",
                    "the bundle has a function with the same JavaScript",
                    I27884, setup -> box("S13:twin")
                            .also("works in every setup, and nothing is"
                                    + " logged")),
            new CaseSpec("s15", "S15 import() of an absolute URL",
                    "loads /acme/unbundled-probe.js; never bundled (profile"
                            + " prod-only)",
                    I27884, offOnly("S15:probe", "UnbundledUrlImportJs")),
            new CaseSpec("s15b", "S15b import() of an absolute URL with"
                    + " vite-ignore",
                    "the same with a vite-ignore comment; never bundled",
                    I27884,
                    offOnly("S15b:probe", "UnbundledUrlImportIgnoredJs")),
            new CaseSpec("s16", "S16 import() of a relative path",
                    "only the build resolves such a path", I27884,
                    setup -> {
                        if (setup.bundled()) {
                            return box("S16:loaded");
                        }
                        if (setup.refused()) {
                            return thrown("UnbundledJs").withBox("Not run");
                        }
                        return nothing().also("sent as a string, the browser"
                                + " can not load the path");
                    }),
            // Definitions that always need the bundle
            new CaseSpec("n1", "N1 JsDefinitionImport",
                    "a definition with imports, which only the build"
                            + " resolves",
                    I27884, needsBundle("N1:imported", "UnbundledImportJs")),
            new CaseSpec("n2", "N2 parent with JsDefinitionImport",
                    "a plain method of a definition whose parent has imports",
                    I27884, needsBundle("N2:plain", "UnbundledImportChildJs")),
            new CaseSpec("n3", "N3 execution context",
                    "a plain method of a definition with an execution context"
                            + " method",
                    I27884, needsBundle("N3:plain", "UnbundledContextJs")),
            new CaseSpec("r1", "R1 requiresBundle",
                    "a method marked requiresBundle (profile requires-bundle)",
                    I27889, needsBundle("R1:bundled",
                            "UnbundledRequiresBundleJs")),
            // Snippets
            new CaseSpec("sn1", "SN1 DomEventFilter snippet",
                    "adds a keydown listener with a filter for the key x",
                    I27884,
                    setup -> setup.refused() ? thrown("UnbundledSnippets")
                            : result("SN1:keydown").afterKeys("y, then x")),
            new CaseSpec("sn2", "SN2 DomEventData snippet",
                    "adds a keydown listener with event data", I27884,
                    setup -> setup.refused() ? thrown("UnbundledSnippets")
                            : result("SN2:k:data").afterKeys("k")),
            new CaseSpec("sn3", "SN3 JsFunction snippet to a bundled call",
                    "passes a snippet to BundledCallerJs, which the bundle has",
                    I27884, call("SN3:bundled-call:B-call",
                            "UnbundledSnippets")),
            new CaseSpec("sn4", "SN4 JsFunction snippet to an unbundled call",
                    "passes a snippet to UnbundledJs", I27884,
                    call("SN3:unbundled-call:S-call", "UnbundledJs")),
            new CaseSpec("sn5", "SN5 addJsInitializer",
                    "adds a snippet as initializer of the box", I27884,
                    call("SN5:initialized", "UnbundledSnippets")),
            new CaseSpec("sn6", "SN6/SN7 DomEvent filter and EventData",
                    "adds a listener for UnbundledKeyEvent: the filter lets only"
                            + " u through, the event data names the key",
                    I28104,
                    setup -> setup.refused()
                            ? thrown("UnbundledKeyEvent").also("addListener"
                                    + " threw before adding the DOM listener:"
                                    + " pressing u changes nothing")
                            : result("SN6:SN7:u").afterKeys("a, then u")
                                    .also(setup.stringMode()
                                            ? "the server log has no ERROR for"
                                                    + " UnbundledKeyEvent"
                                            : "")),
            new CaseSpec("sn8", "SN8 snippet in a static field",
                    "the holder class is first used in this request; run"
                            + " twice",
                    I27884,
                    setup -> setup.works() ? box("SN8:in-request")
                            : new Expectation(
                                    "result shows «thrown:"
                                            + " IllegalStateException: …"
                                            + "UnbundledStaticSnippets declares"
                                            + " … / cause: none», also after a"
                                            + " second Run",
                                    "^Not run$",
                                    "^thrown: IllegalStateException: com\\."
                                            + "acme\\.addon\\.unbundled\\."
                                            + "UnbundledStaticSnippets declares"
                                            + ".* \\/ cause: none$",
                                    "", "")),
            new CaseSpec("sn9", "SN9 snippet in a static field, outside a"
                    + " request",
                    "the holder class is first initialized in a thread with no"
                            + " VaadinService",
                    I27884, call("SN8:outside", "UnbundledStaticSnippets")),
            new CaseSpec("sn10a", "SN10 variadic snippet with values",
                    "passes joined(p, a, b) to BundledCallerJs", I28104,
                    call("SN10:p:2:a|b:B-call", "UnbundledSnippets")),
            new CaseSpec("sn10b", "SN10 variadic snippet without values",
                    "passes joined(p) to BundledCallerJs", I28104,
                    call("SN10:p:0::B-call", "UnbundledSnippets")),
            new CaseSpec("sn10c", "SN10c spread of the rest parameter",
                    "passes spread(p, a, b), which joins the first argument"
                            + " and the spread rest with the separator |",
                    I28104, call("SN10c:p|a|b", "UnbundledSnippets")),
            new CaseSpec("sn10d", "SN10c spread of an empty rest parameter",
                    "passes spread(p)", I28104,
                    call("SN10c:p", "UnbundledSnippets")),
            new CaseSpec("sn11", "SN11 this of a snippet",
                    "BundledCallerJs calls the snippet as a plain function, so"
                            + " this is undefined, as in the bundled module",
                    I28104, call("SN11:undefined", "UnbundledSnippets")),
            new CaseSpec("sn12", "SN12 DomEventData that does not compile",
                    "adds a keydown listener with a broken value and a valid"
                            + " one (profile prod-only)",
                    I28104,
                    setup -> setup.off()
                            ? result("SN12:null/SN2:k:ok").afterKeys("k")
                                    .also("the browser console, with the"
                                            + " localStorage flag"
                                            + " vaadin.browserLog=true, has"
                                            + " Could not compile the"
                                            + " JavaScript of a snippet")
                            : thrown("UnbundledBrokenSnippets")),
            new CaseSpec("sn13a", "SN13 snippet that does not compile, not"
                    + " called",
                    "passes the broken function to a call that does not call"
                            + " it (profile prod-only)",
                    I28104,
                    setup -> setup.off() ? box("SN13:decoded")
                            : thrown("UnbundledBrokenSnippets")
                                    .withBox("Not run")),
            new CaseSpec("sn13b", "SN13 snippet that does not compile, called",
                    "passes the broken function to a call that calls it and"
                            + " shows what it throws (profile prod-only)",
                    I28104,
                    setup -> setup.off() ? box("SN13:compile error")
                            : thrown("UnbundledBrokenSnippets")
                                    .withBox("Not run")));
}
