package org.vaadin.example;

import java.util.stream.Stream;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;

/**
 * Runs every case of {@link NestedCachedSignalCases} by clicking its "Run"
 * button in {@link MainView}, like a user would.
 */
@SpringBootTest
class NestedCachedSignalTest extends SpringBrowserlessTest {

    @BeforeEach
    void open() {
        navigate(MainView.class);
    }

    static Stream<String> caseIds() {
        return NestedCachedSignalCases.all().stream()
                .map(NestedCachedSignalCases.SignalCase::id);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("caseIds")
    void signalCase(String id) {
        test($(Button.class).id("run-" + id)).click();

        String result = $(Span.class).id("result-" + id).getText();
        System.out.println("CASE " + id + ": " + result);
        Assertions.assertTrue(result.startsWith("PASS"), result);
    }

    @Test
    void issueExample_peekAfterSourceChange_currentValue() {
        Button peek = $(Button.class).id("demo-peek-button");
        Span peeked = $(Span.class).id("demo-peek");

        test(peek).click();
        Assertions.assertEquals("outer.peek() = 11, expected 11",
                peeked.getText());

        test($(Button.class).id("demo-increment")).click();
        test(peek).click();
        Assertions.assertEquals("outer.peek() = 21, expected 21",
                peeked.getText());
    }

    @Test
    void runAll_allCasesPass() {
        test($(Button.class).id("run-all")).click();

        int total = NestedCachedSignalCases.all().size();
        Assertions.assertEquals(total + "/" + total + " passed",
                $(Span.class).id("summary").getText());
    }
}
