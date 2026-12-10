package org.vaadin.example.unreachedmissing;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.assertions.PlaywrightAssertions;

/**
 * The cases of vaadin/flow#27424 that must still build and work with
 * vaadin/flow#27568 ({@link UnreachedMissingView}). Production mode only: a
 * development build renders the unreached definition too and stops. Runs only
 * with the {@code unreached-missing} profile:
 *
 * <pre>
 * rm -rf app/src/main/bundles
 * mvn clean -Pit,unreached-missing verify -pl app
 * </pre>
 */
class UnreachedMissingIT {

    private static final String BASE_URL = System.getProperty("it.baseUrl",
            "http://localhost:8080");
    private static final Path BUILD = Path
            .of("target/classes/META-INF/VAADIN/webapp/VAADIN/build");
    private static final Path STATS = Path
            .of("target/classes/META-INF/VAADIN/config/stats.json");
    private static final Path IDS = Path
            .of("src/main/frontend/generated/vaadin-js-definition-ids.json");

    private static Playwright playwright;
    private static Browser browser;

    private BrowserContext context;
    private Page page;
    private final List<String> consoleErrors = new ArrayList<>();

    @BeforeAll
    static void launchBrowser() {
        assumeTrue(
                "unreached-missing"
                        .equals(System.getProperty("it.extraCases")),
                "only with the unreached-missing profile");
        playwright = Playwright.create(new Playwright.CreateOptions()
                .setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1")));
        browser = playwright.chromium()
                .launch(new BrowserType.LaunchOptions().setChannel("chrome"));
        PlaywrightAssertions.setDefaultAssertionTimeout(5000);
    }

    @AfterAll
    static void closeBrowser() {
        if (playwright != null) {
            playwright.close();
        }
    }

    @BeforeEach
    void openPage() {
        context = browser.newContext();
        page = context.newPage();
        page.onConsoleMessage(message -> {
            if ("error".equals(message.type())) {
                consoleErrors.add(message.text());
            }
        });
        page.onPageError(error -> consoleErrors.add("page error: " + error));
        page.navigate(BASE_URL + "/unreached-missing");
        page.locator("#u0-run").waitFor();
    }

    @AfterEach
    void closePage() {
        if (context != null) {
            context.close();
        }
    }

    private void assertNoConsoleErrors() {
        page.waitForTimeout(300);
        assertEquals(List.of(), consoleErrors, "the browser logged errors");
    }

    @Test
    void u0_resolvedDefinitionWorks() {
        page.locator("#u0-run").click();
        assertThat(page.locator("#u0-box")).hasText("{zero}");
        assertNoConsoleErrors();
    }

    @Test
    void u6_installedButUndeclaredPackageWorks() {
        page.locator("#u6-run").click();
        assertThat(page.locator("#u6-result")).hasText("value function");
        assertNoConsoleErrors();
    }

    /** U8: the unreached definition is not in the bundle. */
    @Test
    void u8_unreachedDefinitionNotInTheBundle() throws IOException {
        for (String text : List.of("acme-unreached-missing",
                "UnreachedMissingJs")) {
            assertFalse(buildContains(text), text + " is in the bundle");
        }
    }

    /**
     * vaadin/flow#27568 removed the list of functions left out for a missing
     * module, from the ids file and from the bundle stats.
     */
    @Test
    void noLeftOutListInBuildFiles() throws IOException {
        assertFalse(Files.readString(IDS).contains("unresolvedImports"),
                "unresolvedImports in " + IDS);
        assertFalse(
                Files.readString(STATS)
                        .contains("jsDefinitionUnresolvedImports"),
                "jsDefinitionUnresolvedImports in " + STATS);
    }

    private static boolean buildContains(String text) throws IOException {
        try (Stream<Path> files = Files.walk(BUILD)) {
            return files.filter(Files::isRegularFile)
                    .filter(file -> file.toString().endsWith(".js"))
                    .anyMatch(file -> {
                        try {
                            return Files.readString(file).contains(text);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        }
    }
}
