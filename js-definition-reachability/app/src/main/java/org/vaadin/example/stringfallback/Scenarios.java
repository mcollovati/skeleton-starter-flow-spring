package org.vaadin.example.stringfallback;

import java.util.List;

import org.vaadin.example.PageHelp.CaseGroup;
import org.vaadin.example.PageHelp.Help;
import org.vaadin.example.PageHelp.SetupOption;

/**
 * The help of {@link StringFallbackView}: its groups of cases, and the setups
 * that together cover every expectation of the view.
 * {@code scripts/27884-cases.sh} runs the first five setups with
 * {@code StringFallbackIT}, and the two requires-bundle ones by name.
 * <p>
 * The texts are sent to the browser: no quotes and no JavaScript, see
 * {@link CaseSpec}.
 */
final class Scenarios {

    static final List<CaseGroup> GROUPS = List.of(
            new CaseGroup("All cases",
                    "The definitions are in the add-on package"
                            + " com.acme.addon.unbundled, and this page reaches"
                            + " them only by class name. So the optimized"
                            + " production bundle leaves them out, unless the"
                            + " uses-fix profile names them with @Uses. With"
                            + " CSP mode off, what the bundle lacks is sent as"
                            + " a string; with warn and strict it throws on the"
                            + " server, so it fails as early as possible."),
            new CaseGroup("S1-S16",
                    "Calls of JsInvokers definitions: arguments, results,"
                            + " errors, varargs, Element arguments, page calls"
                            + " and this. S12 and S13 also use bundled"
                            + " functions, so part of them always runs from the"
                            + " bundle. S15 and S16 load modules: an absolute"
                            + " URL works as a string, a relative path only"
                            + " from the bundle."),
            new CaseGroup("N1-N3, R1",
                    "Definitions that always need the bundle: imports, an"
                            + " execution context, or a method marked"
                            + " requiresBundle. They are never sent as"
                            + " strings."),
            new CaseGroup("SN1-SN9",
                    "Snippets: event filters, event data, JsFunction values"
                            + " and initializers, also kept in static fields;"
                            + " and SN6, the filter and event data of a"
                            + " DomEvent class. Same rules as the calls"
                            + " (vaadin/flow#28104)."),
            new CaseGroup("SN10-SN13",
                    "Details of the string form of snippets: variadic"
                            + " parameters and their spread, this, and snippets"
                            + " whose JavaScript does not compile, which fail"
                            + " only where they run."));

    static final List<SetupOption> SETUPS = List.of(
            new SetupOption("off", true, "off", "prod-only",
                    "The bundle lacks the definitions and the browser may"
                            + " compile strings: calls, snippets, filters and"
                            + " event data run as strings. N1 to N3 still need"
                            + " the bundle."),
            new SetupOption("warn", true, "warn", "prod-only",
                    "Every definition the bundle lacks throws on the server,"
                            + " also SN6. Warn behaves like strict, although"
                            + " its header only reports."),
            new SetupOption("strict", true, "strict", "prod-only",
                    "The same as warn, with the enforced header."),
            new SetupOption("uses-fix-off", true, "off", "uses-fix,prod-only",
                    "The bundle has the definitions: everything runs from"
                            + " the bundle. S15, SN12 and SN13 are never"
                            + " bundled, so they still run as strings. Open"
                            + " /uses-fix first and come here through the"
                            + " menu: the modules of N1 load only with that"
                            + " view (vaadin/flow#27821)."),
            new SetupOption("uses-fix-strict", true, "strict",
                    "uses-fix,prod-only",
                    "From the bundle as well; S15, SN12 and SN13 throw. Open"
                            + " /uses-fix first, as above."),
            new SetupOption("requires-bundle-off", true, "off",
                    "requires-bundle",
                    "R1: a method marked requiresBundle is never sent as a"
                            + " string. Only with Flow that has"
                            + " vaadin/flow#27889."),
            new SetupOption("requires-bundle-strict", true, "strict",
                    "requires-bundle", "R1 throws on the server."),
            new SetupOption("development mode", false, "", "",
                    "The dev bundle has every definition, so everything runs"
                            + " from it. StringFallbackIT does not cover"
                            + " this; S15, SN12 and SN13 can not be built"
                            + " here."));

    static final String NOTE = "scripts/27884-cases.sh runs the first five"
            + " with StringFallbackIT, and the requires-bundle ones when"
            + " named.";

    static final Help HELP = new Help(GROUPS, SETUPS, NOTE);

    private Scenarios() {
    }
}
