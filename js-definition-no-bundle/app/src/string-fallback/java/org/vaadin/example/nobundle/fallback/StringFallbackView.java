package org.vaadin.example.nobundle.fallback;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsStringFallback;
import com.vaadin.flow.router.Route;

/**
 * Profile string-fallback (vaadin/flow#28105): code that sends JavaScript as
 * a string, as an add-on the application can not change does, and the
 * {@link JsStringFallback} interface the application adds for it. With the CSP
 * mode warn or strict, the server sends the id of the fallback function, so a
 * development bundle that lacks it must be rebuilt.
 */
@Route("string-fallback")
public class StringFallbackView extends Div {

    @JsDefinition
    @JsStringFallback
    public interface FallbackJs extends JsInvokers {
        @JsExpression("this.textContent = 'FB1:' + $0")
        PendingJavaScriptResult mark(String text);
    }

    public StringFallbackView() {
        setId("fb1-target");
        setText("FB1:waiting");
        getElement().executeJs("this.textContent = 'FB1:' + $0", "ok");
    }
}
