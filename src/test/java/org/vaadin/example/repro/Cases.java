package org.vaadin.example.repro;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.vaadin.example.repro.ProductionModeCases.Build;
import org.vaadin.example.repro.ProductionModeCases.Case;
import org.vaadin.example.repro.ProductionModeCases.CaseBuilder;
import org.vaadin.example.repro.ProductionModeCases.Result;
import org.vaadin.example.repro.ProductionModeCases.Source;

import static org.vaadin.example.repro.ProductionModeCases.c;
import static org.vaadin.example.repro.ProductionModeCases.r;

/**
 * The cases for the Spring Boot application.
 * <p>
 * The expected results for {@code main} are the behavior of Flow before PR
 * #28111. The expected results for {@code pr} differ only where the PR
 * documents a change: with a build value, a different runtime value is ignored
 * and one error is logged. Without a build value, the PR must behave like
 * {@code main}.
 */
final class Cases {

    static final String ORDER_NOTE = "known difference: order of the runtime "
            + "sources, https://github.com/vaadin/flow/pull/28111#issuecomment-7909786691";

    static final String PACKAGE_NOTE = "not decided: a package-prefixed "
            + "system property alone";


    static final Source SYSTEM_PROPERTY = new Source("sys",
            (c, v) -> c.sys("vaadin.productionMode", v));
    static final Source PACKAGE_PROPERTY = new Source("pkg",
            (c, v) -> c.sys("com.vaadin.flow.spring.productionMode", v));
    static final Source PACKAGE_PROPERTY_LOWER = new Source("pkg-lower",
            (c, v) -> c.sys("com.vaadin.flow.spring.productionmode", v));
    static final Source CONTEXT_PARAMETER = new Source("ctx",
            (c, v) -> c.arg(
                    "--server.servlet.context-parameters.productionMode="
                            + v));
    static final Source SERVLET_PARAMETER = new Source("init",
            (c, v) -> c.sys("repro.servlet-init.productionMode", v));
    static final Source SERVLET_PARAMETER_LOWER = new Source("init-lower",
            (c, v) -> c.sys("repro.servlet-init.productionmode", v));
    static final Source SPRING_PROPERTY = new Source("prop",
            (c, v) -> c.prop("vaadin.productionMode", v));
    static final Source SPRING_RELAXED = new Source("relaxed",
            (c, v) -> c.prop("vaadin.production-mode", v));
    static final Source ENVIRONMENT = new Source("env",
            (c, v) -> c.env("VAADIN_PRODUCTIONMODE", v));
    static final Source ARGUMENT = new Source("arg",
            (c, v) -> c.arg("--vaadin.productionMode=" + v));

    private Cases() {
    }

    static Stream<Case> spring() {
        List<Case> cases = new ArrayList<>();

        // --- No build value: the runtime value is used, as before the PR.
        cases.add(c("n-none", Build.NONE).expect(r(false, false),
                r(false, false)));
        for (Source source : List.of(SYSTEM_PROPERTY, CONTEXT_PARAMETER,
                SPRING_PROPERTY, SPRING_RELAXED, ENVIRONMENT, ARGUMENT)) {
            cases.add(c("n", Build.NONE, source, "true")
                    .expect(r(true, true), r(true, true)));
        }
        for (Source source : List.of(SERVLET_PARAMETER,
                SERVLET_PARAMETER_LOWER)) {
            cases.add(c("n", Build.NONE, source, "true")
                    .expect(r(false, true), r(false, true)));
        }
        for (Source source : List.of(PACKAGE_PROPERTY,
                PACKAGE_PROPERTY_LOWER)) {
            cases.add(c("n", Build.NONE, source, "true").expect(
                    r(false, false), r(false, false), PACKAGE_NOTE));
        }

        // --- No build value, two sources: the order of the sources.
        cases.add(c("o-sys-arg", Build.NONE)
                .sys("vaadin.productionMode", "false")
                .arg("--vaadin.productionMode=true")
                .expect(r(false, false), r(false, false), ORDER_NOTE));
        cases.add(c("o-prop-init", Build.NONE)
                .prop("vaadin.productionMode", "true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(true, true), r(true, true), ORDER_NOTE));
        cases.add(c("o-env-init", Build.NONE)
                .env("VAADIN_PRODUCTIONMODE", "true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(true, true), r(true, true), ORDER_NOTE));
        cases.add(c("o-sys-init", Build.NONE)
                .sys("vaadin.productionMode", "true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(true, true), r(true, true)));
        cases.add(c("o-ctx-init", Build.NONE)
                .arg("--server.servlet.context-parameters.productionMode=true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(true, false), r(true, false)));
        cases.add(c("o-pkg-init", Build.NONE)
                .sys("com.vaadin.flow.spring.productionMode", "true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(false, true), r(false, true)));

        // --- A build value, and a different runtime value from one source.
        // Documented change: the build value is used, and one error is
        // logged.
        for (Build build : List.of(Build.TRUE, Build.FALSE)) {
            boolean buildValue = build == Build.TRUE;
            String prefix = buildValue ? "t" : "f";
            String other = String.valueOf(!buildValue);
            Result buildWins = r(buildValue, buildValue, 1);

            cases.add(c(prefix + "-none", build).expect(
                    r(buildValue, buildValue), r(buildValue, buildValue)));
            // Same value as the build: accepted without an error
            cases.add(c(prefix + "-same", build, SYSTEM_PROPERTY,
                    String.valueOf(buildValue)).expect(
                            r(buildValue, buildValue),
                            r(buildValue, buildValue)));

            // Before the PR, these won over the build value
            for (Source source : List.of(SYSTEM_PROPERTY, SPRING_PROPERTY,
                    SPRING_RELAXED, ENVIRONMENT, ARGUMENT)) {
                cases.add(c(prefix, build, source, other).expect(
                        r(!buildValue, !buildValue), buildWins));
            }
            // Before the PR, these won for the servlet only
            for (Source source : List.of(SERVLET_PARAMETER,
                    SERVLET_PARAMETER_LOWER)) {
                cases.add(c(prefix, build, source, other).expect(
                        r(buildValue, !buildValue), buildWins));
            }
            // Before the PR, the build value already won over these
            cases.add(c(prefix, build, CONTEXT_PARAMETER, other).expect(
                    r(buildValue, buildValue), buildWins));
            for (Source source : List.of(PACKAGE_PROPERTY,
                    PACKAGE_PROPERTY_LOWER)) {
                cases.add(c(prefix, build, source, other).expect(
                        r(buildValue, buildValue), buildWins));
            }
        }
        return ProductionModeCases.filter(cases);
    }
}
