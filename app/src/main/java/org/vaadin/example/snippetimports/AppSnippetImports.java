package org.vaadin.example.snippetimports;

import com.acme.addon.SnippetImportJs;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.DomEventData;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsDefinitionImport;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsFunctionParameterNames;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsSnippets;

/**
 * The definitions of the application for vaadin/flow#27853 (imports in
 * {@code JsSnippets}). {@link SnippetImportView} uses each one.
 */
public final class AppSnippetImports {

    private AppSnippetImports() {
    }

    /** Calls that get a snippet function and run it. No imports. */
    @JsDefinition
    public interface StatusJs extends JsInvokers {

        @JsExpression("this.textContent = $0($1);")
        void apply(JsFunction function, String argument);

        @JsExpression("this.textContent = $0.call(this, $1, 'extra');")
        void applyWithThis(JsFunction function, String argument);

        @JsExpression("$0(this);")
        void render(JsFunction function);

        @JsExpression("return $0($1);")
        PendingJavaScriptResult result(JsFunction function, String argument);
    }

    /**
     * N7: extends the add-on snippets and imports another {@code format} from
     * a module of the project. The inherited methods keep the {@code format}
     * of the add-on, the own method gets the one of the project.
     */
    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js", defaultExport = "format")
    public interface AppSnippetJs extends SnippetImportJs {

        @JsExpression("return format($0);")
        JsFunction appFormat(String text);
    }

    /** N8: an npm package, which Flow already depends on. */
    @JsDefinition
    @JsDefinitionImport(from = "lit", exports = { "html", "render" })
    public interface LitSnippetJs extends JsSnippets {

        @JsExpression("render(html`<i class=\"lit\">${$0}</i>`, target);")
        @JsFunctionParameterNames("target")
        JsFunction renderer(String text);
    }

    /** N9: an invoker and a snippet import the same module. */
    @JsDefinition
    @JsDefinitionImport(from = "./app-counter.js", exports = "counter")
    public interface CounterJs extends JsInvokers {

        @JsExpression("counter.value += 1;")
        void increment();
    }

    @JsDefinition
    @JsDefinitionImport(from = "./app-counter.js", exports = "counter")
    public interface CounterSnippetJs extends JsSnippets {

        @JsExpression("return 'count ' + counter.value;")
        JsFunction reader();
    }

    /**
     * N10: names an export the module does not have. Nothing checks it, so
     * the name is {@code undefined} and the call fails in the browser.
     */
    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js", exports = "notExported")
    public interface MissingExportSnippetJs extends JsSnippets {

        @JsExpression("return notExported($0);")
        JsFunction call(String text);
    }

    /** N11: used when the view is attached, in the first response. */
    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js", exports = "shout")
    public interface AttachSnippetJs extends JsSnippets {

        @JsExpression("return shout($0 + ' ' + text);")
        @JsFunctionParameterNames("text")
        JsFunction shouter(String prefix);
    }

    // Refused in Java

    /** Y1: a parameter of the function with the name of an import. */
    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js", exports = "shout")
    public interface ParameterHidesImportJs extends JsSnippets {

        @JsExpression("return shout;")
        @JsFunctionParameterNames("shout")
        JsFunction echo();
    }

    /**
     * Y2: event data, whose function has the parameters {@code event} and
     * {@code element}, with an import named {@code element}.
     */
    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js", namespace = "element")
    public interface EventParameterHidesImportJs extends JsSnippets {

        @JsExpression("return element.shout('x');")
        DomEventData<String> shouted();
    }

    /**
     * Y3: an import that names nothing. Unlike JsModuleInvokers, a snippet
     * runs on no module.
     */
    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js")
    public interface NoNamesSnippetJs extends JsSnippets {

        @JsExpression("return 1;")
        JsFunction one();
    }

    /**
     * Y4: the import is on an interface that declares no method; the method
     * is inherited, so the import would reach no JavaScript.
     */
    public interface PlainSnippetParent extends JsSnippets {

        @JsExpression("return shout('x');")
        JsFunction shouted();
    }

    @JsDefinition
    @JsDefinitionImport(from = "./app-format.js", exports = "shout")
    public interface ImportOnEmptySnippetJs extends PlainSnippetParent {
    }
}
