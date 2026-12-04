package org.vaadin.example.fallbacks;

import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.js.JsStringFallback;

/**
 * String JavaScript that flow-viritin 3.9.1 sends.
 * Pasted from the warnings of the warn mode.
 */
@JsDefinition
@JsStringFallback
public interface ViritinFallbacks extends JsInvokers {

    @JsExpression("    const md = window.markdownit(); \n    const input = $0;\n    this.markdown = input;\n    const html = md.render(input);\n    this.innerHTML = html;\n")
    PendingJavaScriptResult markdownItStrategySetMarkdown(Object arg0);

    @JsExpression("\n$0.querySelector('vaadin-avatar').style.setProperty('--vaadin-avatar-user-color', null);$0.querySelector('vaadin-avatar').setAttribute('has-color-index', true);")
    PendingJavaScriptResult markdownMessageSetAvatarColor();

    @JsExpression("return window[$0].getItem($1);")
    PendingJavaScriptResult webStorageGetItem(Object arg0, Object arg1);

    @JsExpression("this.innerHTML = $0")
    PendingJavaScriptResult richTextSend(Object arg0);

    @JsExpression("this.scrollTop = $0")
    PendingJavaScriptResult vScrollerSetScrollTop(Object arg0);

    @JsExpression("    var self = this;\n    this.addEventListener(\"scroll\", function(e) {\n        // if rather close the the end, fire it!\n        if(self.scrollTop + self.clientHeight > (self.scrollHeight - self.clientHeight/4)) {\n            var e = new Event(\"scroll-to-end\");\n            self.dispatchEvent(e);\n        }\n    });\n")
    PendingJavaScriptResult vScrollerOnAttach();

    @JsExpression("window[$0].setItem($1,$2)")
    PendingJavaScriptResult webStorageSetItem(Object arg0, Object arg1, Object arg2);
}
