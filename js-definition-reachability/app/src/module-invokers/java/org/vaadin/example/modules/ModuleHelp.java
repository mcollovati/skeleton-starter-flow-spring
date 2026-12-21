package org.vaadin.example.modules;

import java.util.List;

import org.vaadin.example.PageHelp.CaseGroup;
import org.vaadin.example.PageHelp.Help;
import org.vaadin.example.PageHelp.SetupOption;

/**
 * The help of the module views (vaadin/flow#27425). The texts are sent to the
 * browser: no quotes and no JavaScript, see {@code PageHelp}.
 */
final class ModuleHelp {

    static final Help HELP = new Help(List.of(
            new CaseGroup("M1-M15",
                    "Module definitions (JsModuleInvokers): each calls the"
                            + " exports of one module, with the module as this."
                            + " The module must load with the route, so a call"
                            + " runs before the calls that follow it in the"
                            + " same round trip: the box shows init, then"
                            + " after:ready. M2 comes here from /module-start"
                            + " through the router, M10 goes on to"
                            + " /module-other. M14 and M15 record the order of"
                            + " element and module calls in one click."),
            new CaseGroup("F1, F2",
                    "Module definitions that this route does not reach, called"
                            + " through reflection: one reached only by"
                            + " /module-other, and one that no route reaches."
                            + " Production mode only."),
            new CaseGroup("R1-R7",
                    "Module definitions that Flow refuses in Java, such as"
                            + " one with only a named import, or one that also"
                            + " extends JsInvokers. R6 calls an export the"
                            + " module does not have, so it fails in the"
                            + " browser.")),
            List.of(new SetupOption("module-invokers strict", true, "strict",
                    "module-invokers",
                    "The modules load with the chunks of the routes that"
                            + " reach them."),
                    new SetupOption("module-invokers development mode", false,
                            "", "module-invokers",
                            "Everything is in the dev bundle. F1 and F2 are"
                                    + " for production only.")),
            "ModuleCallsIT checks every row: mvn clean -Pit,module-invokers"
                    + " verify -pl app -Dit.test=ModuleCallsIT, and in"
                    + " development mode with -Dit.devMode=true. The add-on"
                    + " needs the profile too, which the build of the whole"
                    + " project gives it.");

    private ModuleHelp() {
    }
}
