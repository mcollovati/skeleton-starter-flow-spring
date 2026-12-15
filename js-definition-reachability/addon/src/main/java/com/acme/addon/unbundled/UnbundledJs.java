package com.acme.addon.unbundled;

import com.vaadin.flow.component.page.JavaScriptResult;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.dom.Element;
import com.vaadin.flow.dom.JsFunction;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * A definition that can run without the bundle: it extends
 * {@link JsInvokers}, has no {@code @JsDefinitionImport} and no execution
 * context. With CSP mode {@code off} its calls must be sent as strings.
 */
@JsDefinition
public interface UnbundledJs extends JsInvokers {

    /** Data with record components, for S4b. */
    record Info(String name, int size) {
    }

    // S1: the argument must arrive as data, not be put into the script
    @JsExpression("this.textContent = 'S1:' + $0;")
    void setText(String text);

    // S2
    @JsExpression("this.textContent = 'S2:no-args';")
    void noArgs();

    // S3
    @JsExpression("this.textContent = 'S3:' + $0 + ':' + $1.length + ':' + $1.join('|');")
    void joined(String prefix, String... parts);

    // S4
    @JsExpression("return $0 * 2; // S4:")
    JavaScriptResult<Integer> twice(int value);

    // S4b
    @JsExpression("return { name: 'S4b:' + $0, size: $0.length };")
    JavaScriptResult<Info> info(String name);

    // S5
    @JsExpression("await new Promise(resolve => setTimeout(resolve, 10)); return 'S5:awaited';")
    JavaScriptResult<String> awaited();

    // S6
    @JsExpression("throw new Error('S6:failure ' + $0);")
    PendingJavaScriptResult fail(String reason);

    // S7: no @JsExpression, runs "return this.prepend(...$0);". No other
    // definition declares prepend
    void prepend(String... texts);

    // S8
    @JsExpression("this.textContent = 'S8:' + ($0 ? $0.id : 'null');")
    void describe(Element other);

    // S10: a trailing line comment must not swallow the closing brace
    @JsExpression("this.textContent = 'S10:commented'; // S10: trailing comment")
    void commented();

    // S11: counts the runs
    @JsExpression("this.textContent = 'S11:' + (Number(this.dataset.count || 0) + 1); this.dataset.count = this.textContent.substring(4);")
    void count();

    // S16: a ./ path is resolved only by the build, so this fails in the
    // browser when sent as a string (as the PR documents)
    @JsExpression("const module = await import('./acme-module.js'); this.textContent = 'S16:loaded';")
    void relativeImport();

    // SN4: a snippet that the bundle lacks, passed to a call that the bundle
    // lacks too
    @JsExpression("$0(this, 'S-call'); // SN4:")
    void callWith(JsFunction function);
}
