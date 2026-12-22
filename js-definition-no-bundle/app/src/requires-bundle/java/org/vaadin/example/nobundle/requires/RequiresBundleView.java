package org.vaadin.example.nobundle.requires;

import java.util.List;

import org.vaadin.example.nobundle.CaseRow;
import org.vaadin.example.nobundle.Expectation;
import org.vaadin.example.nobundle.PageHelp;
import org.vaadin.example.nobundle.Setup;
import org.vaadin.example.nobundle.Setups;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Profile requires-bundle (vaadin/flow#28107): JavaScript that only works as
 * the build writes it into the bundle, marked with
 * {@code @JsExpression(requiresBundle = true)}.
 * <p>
 * The expressions read {@code VITE_ENABLED}, a constant of the {@code define}
 * section of Flow's Vite configuration: the build replaces it with
 * {@code true}, and nothing defines it in the browser. So from the bundle the
 * box shows {@code RBn:true}, and as a string the browser throws
 * {@code ReferenceError: VITE_ENABLED is not defined}. It stands in for any
 * JavaScript the build has to process, such as a constant of a project's own
 * vite.config.ts or syntax that has to be transpiled.
 * <p>
 * Without the attribute (profile requires-bundle-control) the same JavaScript
 * is sent as a string in development mode with CSP off and fails. Flow before
 * #28107 ignores the attribute: compiled against #28107 and run on an older
 * Flow, this page behaves like the control.
 * <p>
 * Every expression has a marker comment ({@code RB1-js} and so on), so
 * RequiresBundleIT can tell from the UIDL responses whether it was sent as a
 * string.
 */
@Route("requires-bundle")
public class RequiresBundleView extends Div implements PageHelp {

    // RB1 and RB2: one interface. RB1 needs the build, RB2 would run as a
    // string, but the attribute on RB1 makes the whole interface need the
    // bundle
    @JsDefinition
    public interface BuildConstantJs extends JsInvokers {
        @JsExpression(value = "this.textContent = 'RB1:' + VITE_ENABLED; // RB1-js", requiresBundle = true)
        void constant();

        @JsExpression("this.textContent = 'RB2:plain'; // RB2-js")
        void plain();
    }

    // RB3: the attribute on a method that the definition inherits from an
    // interface without @JsDefinition
    public interface BuildConstantParent extends JsInvokers {
        @JsExpression(value = "this.textContent = 'RB3:' + VITE_ENABLED; // RB3-js", requiresBundle = true)
        void inherited();
    }

    @JsDefinition
    public interface BuildConstantChildJs extends BuildConstantParent {
    }

    // H5: changed by scripts/requires-bundle-cases.sh with the dev loop. Keep
    // the expression on one line: the script edits it with sed
    @JsDefinition
    public interface HotRequiresJs extends JsInvokers {
        @JsExpression(value = "this.textContent = 'H5:' + VITE_ENABLED + ':v1';", requiresBundle = true)
        void mark();
    }

    public RequiresBundleView() {
        Setup setup = Setup.current();
        add(new H2("JavaScript that requires the bundle (vaadin/flow#28107)"));
        add(new Paragraph(setup.describe()));
        add(new Paragraph("Each expression reads VITE_ENABLED, which the build"
                + " replaces with true and which the browser does not know. So"
                + " it works only from the bundle; sent as a string, the"
                + " browser throws a ReferenceError and the box keeps its"
                + " text."));
        String arrival = setup.hotdeploy()
                ? "from the frontend development server"
                : "from the bundle: requiresBundle keeps it from being sent"
                        + " as a string, so development mode rebuilds the"
                        + " development bundle for it";
        Expectation flowBefore = Expectation.unchanged("with Flow before"
                + " #28107 and CSP off, without a project bundle, it is sent"
                + " as a string and the console shows ReferenceError:"
                + " VITE_ENABLED is not defined");
        add(CaseRow.of("rb1", "RB1 requiresBundle",
                "BuildConstantJs.constant, marked requiresBundle",
                Expectation.box("RB1:true")
                        .also(alsoCheck(setup, flowBefore)),
                arrival,
                box -> box.getElement().executeJs(BuildConstantJs.class)
                        .constant()));
        add(CaseRow.of("rb2", "RB2 other method, same interface",
                "BuildConstantJs.plain, which has no attribute and would run"
                        + " as a string",
                Expectation.box("RB2:plain"),
                setup.hotdeploy() ? arrival
                        : "from the bundle, as the interface has a method with"
                                + " requiresBundle; the UIDL has no RB2"
                                + " marker",
                box -> box.getElement().executeJs(BuildConstantJs.class)
                        .plain()));
        add(CaseRow.of("rb3", "RB3 inherited requiresBundle",
                "BuildConstantChildJs.inherited, declared with requiresBundle"
                        + " in an interface without @JsDefinition",
                Expectation.box("RB3:true")
                        .also(alsoCheck(setup, flowBefore)),
                arrival,
                box -> box.getElement().executeJs(BuildConstantChildJs.class)
                        .inherited()));
        add(CaseRow.of("h5", "H5 requiresBundle, for the dev loop",
                "HotRequiresJs.mark; scripts/requires-bundle-cases.sh changes"
                        + " its v1 and applies the change",
                Expectation.box("H5:true:v1"), arrival,
                box -> box.getElement().executeJs(HotRequiresJs.class)
                        .mark()));
    }

    private static String alsoCheck(Setup setup, Expectation flowBefore) {
        return setup.devBundle() && setup.off()
                ? "the startup log names this definition after Detected"
                        + " JavaScript that the bundle does not carry, not in"
                        + " the as a string line. Before #28107: "
                        + flowBefore.description()
                : "";
    }

    @Override
    public Help help() {
        return new Help(List.of(
                new CaseGroup("RB1-RB3",
                        "@JsExpression(requiresBundle = true) on JavaScript"
                                + " that only works as the build writes it: it"
                                + " reads VITE_ENABLED, which the build"
                                + " replaces with true. With CSP off,"
                                + " development mode must rebuild the"
                                + " development bundle for it instead of"
                                + " sending it as a string, for the whole"
                                + " interface (RB2) and for an inherited"
                                + " method (RB3). Flow before #28107 ignores"
                                + " the attribute, sends RB1-RB3 as strings,"
                                + " and RB1 and RB3 fail with ReferenceError."),
                new CaseGroup("H5",
                        "With the dev loop and CSP off, a change of a function"
                                + " with requiresBundle must restart and"
                                + " rebuild the bundle, as it can not run as a"
                                + " string. scripts/requires-bundle-cases.sh"
                                + " checks it."),
                new CaseGroup("Control",
                        "The profile requires-bundle-control has the RB1"
                                + " JavaScript without the attribute: with CSP"
                                + " off it is sent as a string and fails, in"
                                + " every Flow version. That is what the"
                                + " attribute is for.")),
                List.of(new SetupOption("rb-dev-off",
                        "Rebuilt for BuildConstantJs and BuildConstantChildJs;"
                                + " every row shows its text",
                        Setups.devCommands("requires-bundle", "off", false),
                        Setups.devOn("off")),
                        new SetupOption("rb-dev-strict",
                                "Rebuilt anyway; every row shows its text",
                                Setups.devCommands("requires-bundle",
                                        "strict", false),
                                Setups.devOn("strict")),
                        new SetupOption("rb-prod-off",
                                "The production build puts them in the"
                                        + " bundle; every row shows its text",
                                Setups.prodCommands("requires-bundle", "off"),
                                setup -> setup.productionMode())),
                "scripts/requires-bundle-cases.sh runs them with"
                        + " RequiresBundleIT, also against an older Flow.");
    }
}
