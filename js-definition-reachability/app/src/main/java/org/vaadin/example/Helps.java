package org.vaadin.example;

import java.util.List;

import org.vaadin.example.PageHelp.CaseGroup;
import org.vaadin.example.PageHelp.Help;
import org.vaadin.example.PageHelp.SetupOption;

/**
 * The help of the views in the menu, by topic. {@code /string-fallback} has
 * its own, next to its cases, and the module views have theirs in the
 * module-invokers source folder. The README has the details and the results
 * of each Flow version.
 * <p>
 * The texts are sent to the browser: no quotes and no JavaScript, see
 * {@link PageHelp}.
 */
public final class Helps {

    /** Production mode with strict CSP, no profile: the default. */
    static SetupOption strict(String covers) {
        return new SetupOption("strict", true, "strict", "", covers);
    }

    /** Development mode, no profile. */
    static SetupOption dev(String covers) {
        return new SetupOption("development mode", false, "", "", covers);
    }

    private static final String MISSING_RULE = "With warn and strict the"
            + " box does not change, and the server log has an error that"
            + " names the class and the fix, a  annotation. Since"
            + " vaadin/flow#27884 the call throws on the server, so the result"
            + " stays empty; before, Flow only logged the error and the result"
            + " showed called. With off, since vaadin/flow#27884, the"
            + " JavaScript is sent as a string and the call works.";

    /** {@code /} and {@code /plain}: the add-on that sends strings. */
    public static final Help ADDON_CASES = new Help(List.of(
            new CaseGroup("Cases 1-11, 15",
                    "The add-on sends JavaScript as strings: executeJs,"
                            + " filters, event data, initializers, JsFunction"
                            + " and dynamic imports. Strict CSP refuses them in"
                            + " Java, unless the application declares a"
                            + " fallback for the exact string in"
                            + " AcmeCspFallbacks or AcmeCspFunctionFallbacks"
                            + " (vaadin/flow#26153). Case 5 builds a new"
                            + " string each time, so no fallback can match it."),
            new CaseGroup("Cases 12, 13",
                    "JavaScript that Flow can not see: an inline onclick"
                            + " attribute, and new Function in a web component"
                            + " of the add-on. Only the browser blocks them,"
                            + " when the CSP header is enforced."),
            new CaseGroup("Case 14",
                    "The control: a DomEvent filter and EventData of the"
                            + " add-on, which the build puts in the bundle. It"
                            + " works in every setup."),
            new CaseGroup("/plain",
                    "Uses the AutoFocus of the add-on without catching"
                            + " errors. It opens when the fallback of case 1"
                            + " works, otherwise the view shows an error"
                            + " page.")),
            List.of(strict("The fallbacks run, case 5 is refused in Java,"
                    + " and the browser blocks cases 12 and 13."),
                    new SetupOption("warn", true, "warn", "",
                            "The header only reports, and Flow runs the"
                                    + " strings that have no fallback; the"
                                    + " server log lists them with the add-on"
                                    + " class."),
                    dev("Flow sends no CSP header, so the browser does not"
                            + " block cases 12 and 13.")),
            "AddonCspIT checks the cases in the strict setup: mvn clean -Pit"
                    + " verify -pl app (add -Dit.csp=warn for warn).");

    /** {@code /missing}. */
    public static final Help MISSING_DEFINITION = missing("Run",
            "Calls the add-on definition ReflectedJs, which the view loads by"
                    + " its class name and calls through reflection. The"
                    + " build can not see that, so the optimized bundle"
                    + " leaves its JavaScript out (vaadin/flow#27078). With"
                    + " uses-fix, a @Uses annotation on the view /uses-fix"
                    + " names it, so the bundle has it and the call marks the"
                    + " box.",
            true, "MissingDefinitionIT");

    /** {@code /missing-shorthand}. */
    public static final Help MISSING_SHORTHAND = missing("Run",
            "The same as /missing, with ReflectedShorthandJs, whose method has"
                    + " no JsExpression annotation (vaadin/flow#27441). With"
                    + " uses-fix the call works.",
            true, "ShorthandIT");

    /** {@code /missing-import}. */
    public static final Help MISSING_IMPORT = missing("Run",
            "The same as /missing, with ReflectedImportJs, which imports a"
                    + " module (vaadin/flow#27423). A definition with imports"
                    + " always needs the bundle, so it is never sent as a"
                    + " string, also not with off. With uses-fix, its module"
                    + " is in the chunk of /uses-fix only: open /uses-fix"
                    + " first and come here through the menu, then the call"
                    + " works (vaadin/flow#27821).",
            false, "ImportIT");

    private static Help missing(String cases, String text, boolean asString,
            String it) {
        return new Help(List.of(new CaseGroup(cases, text),
                new CaseGroup("Without uses-fix", MISSING_RULE)),
                List.of(strict("The bundle lacks the definition: the box does"
                        + " not change, and the server log names the class."),
                        new SetupOption("off", true, "off", "", asString
                                ? "The bundle lacks the definition, and the"
                                        + " call runs as a string."
                                : "The bundle lacks the definition, and the"
                                        + " call still fails: imports need"
                                        + " the bundle. The result shows"
                                        + " called, the box does not"
                                        + " change, and the server logs the"
                                        + " error."),
                        new SetupOption("uses-fix-strict", true, "strict",
                                "uses-fix",
                                "The bundle has the definition: the call"
                                        + " works."),
                        dev("The dev bundle has every definition: the call"
                                + " works.")),
                it + " checks the strict and the uses-fix-strict setups:"
                        + " mvn clean -Pit verify -pl app, then mvn clean"
                        + " -Pit,uses-fix verify -pl app. Without uses-fix it"
                        + " still expects the result called, as before"
                        + " vaadin/flow#27884, so it fails on newer Flow.");
    }

    /** {@code /direct-fallback}. */
    public static final Help DIRECT_FALLBACK = new Help(List.of(
            new CaseGroup("Run",
                    "Calls AcmeCspFallbacks, a string fallback interface of"
                            + " the application, directly with executeJs, as"
                            + " application code may do. The build registers"
                            + " its functions under the ids of string"
                            + " fallbacks, so the bundle check must look for"
                            + " them there (vaadin/flow#27078). Expected: the"
                            + " panel scrolls to the bottom, and the server"
                            + " logs nothing about AcmeCspFallbacks.")),
            List.of(strict("The call runs from the bundle."),
                    dev("The call runs from the dev bundle.")),
            "DirectFallbackIT checks it: mvn clean -Pit verify -pl app.");

    /** {@code /shorthand}. */
    public static final Help SHORTHAND = new Help(List.of(
            new CaseGroup("S1-S8",
                    "Methods of a JsInvokers definition without a JsExpression"
                            + " annotation (vaadin/flow#27441): each calls the"
                            + " method of the same name on the element, with"
                            + " arguments, varargs, results, overloads, and a"
                            + " sub-interface of the application."),
            new CaseGroup("S9",
                    "A typo in the method name: the call fails in the browser,"
                            + " and the error handler gets it."),
            new CaseGroup("R1-R3",
                    "Uses that Flow refuses in Java: a page call, which runs on"
                            + " no element, a method from an interface that is"
                            + " not a definition, and a snippet without a"
                            + " JsExpression annotation.")),
            List.of(strict("The calls run from the optimized bundle."),
                    dev("The calls run from the dev bundle.")),
            "ShorthandIT checks every row in the strict setup: mvn clean -Pit"
                    + " verify -pl app.");

    /** {@code /imports}. */
    public static final Help IMPORTS = new Help(List.of(
            new CaseGroup("I1-I12",
                    "Definitions that import names from modules with"
                            + " JsDefinitionImport (vaadin/flow#27423): a"
                            + " default export, named exports and a namespace,"
                            + " from the add-on jar, the project and an npm"
                            + " package; results, varargs, inheritance and page"
                            + " calls. I12 imports a name the module does not"
                            + " export, so it fails in the browser."),
            new CaseGroup("I13",
                    "The order of the calls of one round trip, when one of"
                            + " them imports a module: the calls must run in"
                            + " the order they were made."),
            new CaseGroup("X1-X6",
                    "Imports that Flow refuses in Java, such as reserved"
                            + " names, or the same name from two modules. X1, a"
                            + " snippet with an import, is accepted since"
                            + " vaadin/flow#27853.")),
            List.of(strict("The modules are in the chunk of this view and"
                    + " load with it (vaadin/flow#27821)."),
                    dev("Everything is in the dev bundle.")),
            "ImportIT checks every row in the strict setup: mvn clean -Pit"
                    + " verify -pl app. Some of its tests expect other Flow"
                    + " versions: X1 needs vaadin/flow#27853, and two tests"
                    + " expect modules to load on the first call, as before"
                    + " vaadin/flow#27821; see the README.");

    /** {@code /snippet-imports}. */
    public static final Help SNIPPET_IMPORTS = new Help(List.of(
            new CaseGroup("N1-N11",
                    "Snippets (JsFunction, event data and event filters) that"
                            + " import names from modules (vaadin/flow#27853)."
                            + " A snippet takes its modules when the browser"
                            + " gets it, from the modules that load with the"
                            + " view. N10 imports a name the module does not"
                            + " export, so its call fails in the browser."),
            new CaseGroup("Y1-Y4",
                    "Imports that Flow refuses in Java, for example an import"
                            + " with the name of a parameter."),
            new CaseGroup("Flow version",
                    "Needs Flow with vaadin/flow#27853. Without it, Flow"
                            + " refuses the imports of a snippet, so the view"
                            + " shows an error page.")),
            List.of(strict("The modules load with the view."),
                    dev("Everything is in the dev bundle.")),
            "SnippetImportIT checks every row in the strict setup: mvn clean"
                    + " -Pit verify -pl app, and in development mode with"
                    + " -Dit.devMode=true. It needs vaadin/flow#27853 too.");

    /** {@code /snippet-missing-module} and {@code /snippet-other}. */
    public static final Help SNIPPET_MISSING_MODULE = new Help(List.of(
            new CaseGroup("M1-M3",
                    "/snippet-missing-module uses the snippets of"
                            + " OtherRouteSnippetJs through reflection. Only"
                            + " /snippet-other reaches that interface, so its"
                            + " module loads only with that view. Opened"
                            + " directly, the call of M1 fails and names the"
                            + " module, M2 sends no value and M3 sends no"
                            + " event. After /snippet-other was shown through"
                            + " the router, all three work."),
            new CaseGroup("Flow version",
                    "Needs Flow with vaadin/flow#27853, as /snippet-imports"
                            + " does.")),
            List.of(strict("The module is only in the chunk of"
                    + " /snippet-other."),
                    dev("The dev bundle, as for /snippet-imports.")),
            "SnippetImportIT checks these rows too: mvn clean -Pit verify -pl"
                    + " app.");

    /** {@code /uses-fix}: no cases, it only names definitions. */
    public static final Help USES_FIX = new Help(List.of(new CaseGroup(
            "This view",
            "Has no cases. It names the definitions of /missing,"
                    + " /missing-shorthand, /missing-import and"
                    + " /string-fallback with @Uses, the fix that their error"
                    + " suggests, so the optimized bundle has their JavaScript."
                    + " Their modules load with this view (vaadin/flow#27821),"
                    + " so open it first and go on to those views through the"
                    + " menu.")),
            List.of(new SetupOption("uses-fix-strict", true, "strict",
                    "uses-fix", "The bundle has the definitions."),
                    new SetupOption("uses-fix-off", true, "off", "uses-fix",
                            "The same, with CSP off.")),
            "");

    private Helps() {
    }
}
