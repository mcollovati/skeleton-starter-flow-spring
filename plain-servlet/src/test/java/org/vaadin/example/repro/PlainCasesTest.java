package org.vaadin.example.repro;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.vaadin.example.repro.ProductionModeCases.c;
import static org.vaadin.example.repro.ProductionModeCases.r;

/**
 * The cases for the application without Spring in embedded Jetty.
 * <p>
 * The expected results for {@code main} are the behavior of Flow before PR
 * #28111. The expected results for {@code pr} differ only where the PR
 * documents a change: with a build value, a different runtime value is ignored
 * and one error is logged. Without a build value, the PR must behave like
 * {@code main}.
 */
class PlainCasesTest extends ProductionModeCases {

    static final String PACKAGE_NOTE = "not decided: a package-prefixed "
            + "system property alone";

    static final Source SYSTEM_PROPERTY = new Source("sys",
            (c, v) -> c.sys("vaadin.productionMode", v));
    static final Source PACKAGE_PROPERTY = new Source("pkg",
            (c, v) -> c.sys("org.vaadin.example.plain.productionMode", v));
    static final Source PACKAGE_PROPERTY_LOWER = new Source("pkg-lower",
            (c, v) -> c.sys("org.vaadin.example.plain.productionmode", v));
    static final Source CONTEXT_PARAMETER = new Source("ctx",
            (c, v) -> c.sys("repro.context.productionMode", v));
    static final Source SERVLET_PARAMETER = new Source("init",
            (c, v) -> c.sys("repro.servlet-init.productionMode", v));
    static final Source SERVLET_PARAMETER_LOWER = new Source("init-lower",
            (c, v) -> c.sys("repro.servlet-init.productionmode", v));
    static final Source OTHER_SERVLET_PARAMETER = new Source("other",
            (c, v) -> c.sys("repro.other-servlet-init.productionMode", v));

    @Override
    protected String mainClass() {
        return "org.vaadin.example.plain.PlainApplication";
    }

    static Stream<Case> cases() {
        List<Case> cases = new ArrayList<>();

        // --- No build value: the runtime value is used, as before the PR.
        cases.add(c("n-none", Build.NONE).expect(r(false, false),
                r(false, false)));
        for (Source source : List.of(SYSTEM_PROPERTY, CONTEXT_PARAMETER)) {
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
        // A servlet that is not a Vaadin servlet has no effect
        cases.add(c("n", Build.NONE, OTHER_SERVLET_PARAMETER, "true")
                .expect(r(false, false), r(false, false)));

        // --- No build value, two sources: the order of the sources.
        cases.add(c("o-sys-init", Build.NONE)
                .sys("vaadin.productionMode", "true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(true, true), r(true, true)));
        cases.add(c("o-ctx-init", Build.NONE)
                .sys("repro.context.productionMode", "true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(true, false), r(true, false)));
        cases.add(c("o-pkg-init", Build.NONE)
                .sys("org.vaadin.example.plain.productionMode", "true")
                .sys("repro.servlet-init.productionMode", "false")
                .expect(r(false, true), r(false, true)));
        cases.add(c("o-sys-ctx", Build.NONE)
                .sys("vaadin.productionMode", "false")
                .sys("repro.context.productionMode", "true")
                .expect(r(false, false), r(false, false)));

        // --- A build value, and a different runtime value from one source.
        // Documented change: the build value is used, and one error is
        // logged, also in a servlet container where ServletDeployer creates
        // a configuration for each servlet.
        for (Build build : List.of(Build.TRUE, Build.FALSE)) {
            boolean buildValue = build == Build.TRUE;
            String prefix = buildValue ? "t" : "f";
            String other = String.valueOf(!buildValue);
            Result buildWins = r(buildValue, buildValue, 1);

            cases.add(c(prefix + "-none", build).expect(
                    r(buildValue, buildValue), r(buildValue, buildValue)));
            cases.add(c(prefix + "-same", build, SYSTEM_PROPERTY,
                    String.valueOf(buildValue)).expect(
                            r(buildValue, buildValue),
                            r(buildValue, buildValue)));

            // Before the PR, the system property won over the build value
            cases.add(c(prefix, build, SYSTEM_PROPERTY, other).expect(
                    r(!buildValue, !buildValue), buildWins));
            // Before the PR, these won for the servlet only
            for (Source source : List.of(SERVLET_PARAMETER,
                    SERVLET_PARAMETER_LOWER)) {
                cases.add(c(prefix, build, source, other).expect(
                        r(buildValue, !buildValue), buildWins));
            }
            // Before the PR, the build value already won over these
            for (Source source : List.of(CONTEXT_PARAMETER, PACKAGE_PROPERTY,
                    PACKAGE_PROPERTY_LOWER)) {
                cases.add(c(prefix, build, source, other).expect(
                        r(buildValue, buildValue), buildWins));
            }
            // A servlet that is not a Vaadin servlet: no effect, no error
            cases.add(c(prefix, build, OTHER_SERVLET_PARAMETER, other).expect(
                    r(buildValue, buildValue), r(buildValue, buildValue)));
        }
        return filter(cases);
    }
}
