package org.vaadin.example.nobundle.requires;

import java.util.List;

import org.vaadin.example.nobundle.CaseRow;
import org.vaadin.example.nobundle.Expectation;
import org.vaadin.example.nobundle.PageHelp;
import org.vaadin.example.nobundle.Setups;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsStringFallback;
import com.vaadin.flow.router.Route;

/**
 * Profile requires-bundle-hot (vaadin/flow#28107): hotswaps that add
 * {@code requiresBundle} to JavaScript that ran as a string. Nothing here
 * needs the bundle at startup, so with CSP off and no project bundle the
 * development bundle is not rebuilt and H6-H8 are sent as strings. When the
 * attribute is added, the server sends the function id instead, which the
 * development bundle lacks, so the change needs a restart that rebuilds it.
 * <p>
 * The attribute does not change the function id or the generated text, so a
 * check that compares those does not see the change. scripts/
 * requires-bundle-cases.sh (rb-hotswap-add) adds the attribute with the dev
 * loop:
 * <ul>
 * <li>H8: with apply --no-restart, as an IDE hotswap: JsDefinitionHotswapper
 * must warn that the call needs a restart.</li>
 * <li>H10: as H8, with the attribute added in an interface without
 * {@code @JsDefinition}, in its own file (HotIdeParent), that the definition
 * extends.</li>
 * <li>H7: in an interface without {@code @JsDefinition} that the definition
 * extends, with a plain apply: the dev loop must restart.</li>
 * <li>H9: as H7, with the interface in its own file, so that the dev loop
 * redefines only that interface.</li>
 * <li>H6: in the definition itself, with a plain apply: the dev loop must
 * restart.</li>
 * </ul>
 * Keep each expression on one line: the script edits them with sed.
 */
@Route("requires-bundle-hot")
public class RequiresBundleHotView extends Div implements PageHelp {

    @JsDefinition
    public interface HotAddedJs extends JsInvokers {
        @JsExpression(value = "this.textContent = 'H6:v1';")
        void mark();
    }

    public interface HotAddedParent extends JsInvokers {
        @JsExpression(value = "this.textContent = 'H7:v1';")
        void mark();
    }

    @JsDefinition
    public interface HotAddedChildJs extends HotAddedParent {
    }

    @JsDefinition
    public interface HotSeparateChildJs extends HotSeparateParent {
    }

    @JsDefinition
    public interface HotIdeJs extends JsInvokers {
        @JsExpression(value = "this.textContent = 'H8:v1';")
        void mark();
    }

    @JsDefinition
    public interface HotIdeChildJs extends HotIdeParent {
    }

    /**
     * H11: a hotswap of a fallback interface that changes no JavaScript, only
     * this constant, must not be reported as needing a restart. Keep the
     * constant on one line: the script edits it with sed.
     */
    @JsDefinition
    @JsStringFallback
    public interface HotFallbackJs extends JsInvokers {
        String VERSION = "H11-v1";

        @JsExpression("this.textContent = 'H11:ok';")
        void mark();
    }

    /**
     * H13: the script adds an import of a module that does not exist at the
     * marker comment, with apply --no-restart. Only the error about the module
     * must be logged, not that the call needs a restart, since a restart stops
     * on the module too.
     */
    // H13-import
    @JsDefinition
    public interface HotMissingImportJs extends JsInvokers {
        @JsExpression("this.textContent = 'H13:ok';")
        void mark();
    }

    /**
     * H12: the script adds a method without {@code @JsExpression} at the
     * marker comment, which a fallback interface can not have. The dev loop
     * must report it like any other mistake, not fail on it, and must apply
     * the fix once the method is removed.
     */
    @JsDefinition
    @JsStringFallback
    public interface HotShorthandFallbackJs extends JsInvokers {
        @JsExpression("this.textContent = 'H12:ok';")
        void mark();
        // H12-method
    }

    public RequiresBundleHotView() {
        add(new H2("Adding requiresBundle by hotswap (vaadin/flow#28107)"));
        add(new Paragraph("Start in development mode with CSP off and no"
                + " project bundle: these run as strings. Then add"
                + " requiresBundle = true to an expression in the source and"
                + " apply it; see the help."));
        add(CaseRow.of("h6", "H6 attribute on the definition",
                "HotAddedJs.mark", Expectation.box("H6:v1"),
                "as a string until the attribute is added, then from the"
                        + " bundle after a restart",
                box -> box.getElement().executeJs(HotAddedJs.class).mark()));
        add(CaseRow.of("h7", "H7 attribute in a parent interface",
                "HotAddedChildJs.mark, declared in HotAddedParent, which has"
                        + " no @JsDefinition",
                Expectation.box("H7:v1"),
                "as a string until the attribute is added, then from the"
                        + " bundle after a restart",
                box -> box.getElement().executeJs(HotAddedChildJs.class)
                        .mark()));
        add(CaseRow.of("h9", "H9 attribute in a parent in another file",
                "HotSeparateChildJs.mark, declared in HotSeparateParent, its"
                        + " own file without @JsDefinition",
                Expectation.box("H9:v1"),
                "as a string until the attribute is added, then from the"
                        + " bundle after a restart",
                box -> box.getElement().executeJs(HotSeparateChildJs.class)
                        .mark()));
        add(CaseRow.of("h8", "H8 attribute added by an IDE hotswap",
                "HotIdeJs.mark", Expectation.box("H8:v1"),
                "as a string until the attribute is added; after a hotswap"
                        + " without restart the call finds no function, and"
                        + " the server log must say to restart",
                box -> box.getElement().executeJs(HotIdeJs.class).mark()));
        add(CaseRow.of("h10",
                "H10 attribute added in a parent by an IDE hotswap",
                "HotIdeChildJs.mark, declared in HotIdeParent, its own file"
                        + " without @JsDefinition",
                Expectation.box("H10:v1"),
                "as H8: the server log must say to restart",
                box -> box.getElement().executeJs(HotIdeChildJs.class)
                        .mark()));
        add(CaseRow.of("h11", "H11 fallback hotswapped without a JS change",
                "HotFallbackJs.mark, a @JsStringFallback definition whose"
                        + " constant VERSION is changed by hotswap",
                Expectation.box("H11:ok"),
                "as a string; the hotswap must not log a warning",
                box -> box.getElement().executeJs(HotFallbackJs.class)
                        .mark()));
        add(CaseRow.of("h13", "H13 import of a missing module added",
                "HotMissingImportJs.mark; the script adds an import of"
                        + " ./h13-missing.js by an IDE hotswap, then removes it",
                Expectation.box("H13:ok"),
                "as a string; after the hotswap the server logs only the"
                        + " error about the module",
                box -> box.getElement().executeJs(HotMissingImportJs.class)
                        .mark()));
        add(CaseRow.of("h12", "H12 shorthand method added to a fallback",
                "HotShorthandFallbackJs.mark; the script adds void blur();"
                        + " to the interface, then removes it",
                Expectation.box("H12:ok"),
                "the dev loop reports the mistake and recovers when it is"
                        + " removed",
                box -> box.getElement().executeJs(HotShorthandFallbackJs.class)
                        .mark()));
    }

    @Override
    public Help help() {
        String start = "cd app\nmvn com.vaadin:flow-maven-plugin:VERSION"
                + ":install-dev-cli\n.vaadin/vaadin-dev start --jvm-args"
                + " -Dvaadin.contentSecurityPolicy=off\n";
        return new Help(List.of(
                new CaseGroup("H8",
                        "Add requiresBundle = true to HotIdeJs and hotswap"
                                + " without restart (IDE, or vaadin-dev apply"
                                + " --no-restart). The server must log a"
                                + " warning that the call needs a restart."),
                new CaseGroup("H10",
                        "As H8, adding requiresBundle = true in HotIdeParent."
                                + " The warning must name HotIdeChildJs."),
                new CaseGroup("H7",
                        "Add requiresBundle = true in HotAddedParent and run"
                                + " vaadin-dev apply. The dev loop must"
                                + " restart, and Run h7 must show H7:v1."),
                new CaseGroup("H9",
                        "As H7, with the parent interface in its own file"
                                + " (HotSeparateParent), so that only it is"
                                + " redefined. The dev loop must restart."),
                new CaseGroup("H6",
                        "Add requiresBundle = true in HotAddedJs and run"
                                + " vaadin-dev apply. The dev loop must"
                                + " restart.")),
                List.of(new SetupOption("rb-hotswap-add",
                        "Dev loop, CSP off, no project bundle",
                        Setups.devCommands("", "off", false).lines()
                                .findFirst().orElse("") + "\n" + start
                                + "(edit, then .vaadin/vaadin-dev apply)",
                        Setups.devOn("off"))),
                "scripts/requires-bundle-cases.sh rb-hotswap-add does all"
                        + " three steps; the dev loop compiles only"
                        + " src/main/java, so the script copies this view"
                        + " there for the run.");
    }
}
