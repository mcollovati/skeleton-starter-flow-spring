package org.vaadin.example.dynimports;

import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * D2: imports {@code dynimports/dyn-res.js} from {@code META-INF/frontend} on
 * the class path, as an add-on does from its jar. Change {@code ' v1('} to
 * {@code ' v2('}: the hotswap has to write the path as
 * {@code Frontend/generated/jar-resources/dynimports/dyn-res.js}, as the build
 * does.
 */
@JsDefinition
public interface DynResourceJs extends JsInvokers {

    @JsExpression("const m = await import('./dynimports/dyn-res.js'); this.textContent = m.version + ' v1(' + $0 + ')';")
    void show(String value);
}
