package org.vaadin.example.nobundle;

import java.util.List;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinService;

/**
 * The CSP mode the application runs with (vaadin/flow#28172, #28173), and
 * where it comes from: the build info file of a production build (the
 * contentSecurityPolicy build setting) and the
 * {@code contentSecurityPolicyOverride} runtime property. ModeIT reads the
 * values and the policy header of this page.
 * <p>
 * The property names are written out, so that the page compiles with a Flow
 * before #28172 too.
 */
@Route("mode")
public class ModeView extends Div implements PageHelp {

    public ModeView() {
        DeploymentConfiguration configuration = VaadinService.getCurrent()
                .getDeploymentConfiguration();
        Setup setup = Setup.current();
        add(new H2("The CSP mode (vaadin/flow#28172, #28173)"));
        add(new Paragraph(setup.describe()));
        add(value("mode-csp", "Mode the application runs with", setup.csp()));
        add(value("mode-production", "Production mode",
                String.valueOf(setup.productionMode())));
        add(value("mode-build", "contentSecurityPolicy in the build info",
                setup.buildCsp().isEmpty() ? "none" : setup.buildCsp()));
        add(value("mode-override", "contentSecurityPolicyOverride",
                configuration.getStringProperty(
                        "contentSecurityPolicyOverride", "none")));

        boolean strict = "strict".equals(setup.csp());
        add(CaseRow.of("m1", "M1 string executeJs",
                "Element.executeJs with a JavaScript string",
                strict ? Expectation.resultLike(
                        "«failed: ...»: the strict mode refuses strings",
                        "^failed: ") : Expectation.box("M1:ok"),
                "sent as a string",
                box -> box.getElement()
                        .executeJs("this.textContent = 'M1:' + 'ok'")));
    }

    private static Div value(String id, String label, String value) {
        Span text = new Span(value);
        text.setId(id);
        text.getStyle().set("font-weight", "bold");
        return new Div(new Span(label + ": "), text);
    }

    @Override
    public Help help() {
        return new Help(List.of(
                new CaseGroup("Mode",
                        "The mode the application runs with. Development mode:"
                                + " the contentSecurityPolicyOverride property,"
                                + " off without it. Production mode: the mode"
                                + " of the build, which the override can"
                                + " change only for a build with warn. The"
                                + " former runtime property contentSecurityPolicy"
                                + " stops the startup in both modes."),
                new CaseGroup("Header",
                        "off: no policy header. warn, or development mode:"
                                + " Content-Security-Policy-Report-Only."
                                + " strict in production mode:"
                                + " Content-Security-Policy."),
                new CaseGroup("M1",
                        "A JavaScript string: refused with strict, runs"
                                + " with off and warn.")),
                List.of(new SetupOption("md-*, mp-*",
                        "Each run of scripts/csp-mode-cases.sh starts the"
                                + " application with one build mode and"
                                + " override, and checks this page or that"
                                + " the startup stops",
                        "scripts/csp-mode-cases.sh", setup -> true)),
                "scripts/csp-mode-cases.sh runs all setups.");
    }
}
