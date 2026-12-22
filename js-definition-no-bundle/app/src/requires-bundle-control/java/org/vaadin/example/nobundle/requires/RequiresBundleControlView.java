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
 * Profile requires-bundle-control (vaadin/flow#28107): the JavaScript of RB1
 * without {@code requiresBundle}. With CSP off and no bundle of the project,
 * development mode sends it as a string, and the browser throws
 * {@code ReferenceError: VITE_ENABLED is not defined}, in every Flow version.
 * It shows what the attribute is for. A separate profile, as a bundle rebuilt
 * for the requires-bundle cases would carry this one too.
 * <p>
 * Since vaadin/flow#28173, a production build with the CSP mode off (the
 * default) makes no bundle for it either, so it fails in production mode too
 * (scripts/csp-mode-cases.sh mp-control).
 */
@Route("requires-bundle-control")
public class RequiresBundleControlView extends Div implements PageHelp {

    @JsDefinition
    public interface UnmarkedConstantJs extends JsInvokers {
        @JsExpression("this.textContent = 'RB0:' + VITE_ENABLED; // RB0-js")
        void constant();
    }

    public RequiresBundleControlView() {
        Setup setup = Setup.current();
        add(new H2("Control: the same JavaScript without requiresBundle"
                + " (vaadin/flow#28107)"));
        add(new Paragraph(setup.describe()));
        Expectation expected = setup.strings()
                ? Expectation.unchanged("sent as a string, the console shows"
                        + " ReferenceError: VITE_ENABLED is not defined")
                : Expectation.box("RB0:true");
        add(CaseRow.of("rb0", "RB0 no requiresBundle",
                "UnmarkedConstantJs.constant, which reads VITE_ENABLED but has"
                        + " no attribute",
                expected,
                setup.strings() ? "sent as a string; the UIDL has the RB0"
                        + " marker" : "from the bundle or the development"
                                + " server",
                box -> box.getElement().executeJs(UnmarkedConstantJs.class)
                        .constant()));
    }

    @Override
    public Help help() {
        return new Help(List.of(new CaseGroup("RB0",
                "The JavaScript of RB1 without requiresBundle. With CSP off"
                        + " and no project bundle it is sent as a string and"
                        + " fails with ReferenceError, in every Flow version:"
                        + " the build can not tell that it needs processing."
                        + " With strict it runs from the bundle. In production"
                        + " mode it runs from the bundle only when the build"
                        + " makes one: since vaadin/flow#28173, a build with"
                        + " the CSP mode off (the default) does not, so it"
                        + " fails there too.")),
                List.of(new SetupOption("rb-control-off",
                        "No rebuild; RB0 is sent as a string and fails",
                        Setups.devCommands("requires-bundle-control", "off",
                                false),
                        Setups.devOn("off")),
                        new SetupOption("mp-control",
                                "Built with the default (off): no production"
                                        + " bundle; RB0 is sent as a string"
                                        + " and fails",
                                Setups.prodCommands("requires-bundle-control",
                                        "off"),
                                setup -> setup.productionMode())),
                "scripts/requires-bundle-cases.sh rb-control-off and"
                        + " scripts/csp-mode-cases.sh mp-control run it.");
    }
}
