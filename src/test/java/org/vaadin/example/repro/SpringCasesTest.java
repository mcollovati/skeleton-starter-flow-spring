package org.vaadin.example.repro;

import java.util.stream.Stream;

/** The cases for the Spring Boot application, see {@link Cases}. */
class SpringCasesTest extends ProductionModeCases {

    static Stream<Case> cases() {
        return Cases.spring();
    }

    @Override
    protected String mainClass() {
        return "org.vaadin.example.Application";
    }
}
