package org.vaadin.example.initializers;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.shared.Registration;

/** An element with two independent initializers, A and B. */
public class TwoInitializers extends Div {

    private final String name;
    private Registration a;
    private final Registration b;

    public TwoInitializers(String name) {
        super(name);
        this.name = name;
        a = getElement().addJsInitializer(
                ProbeBox.JS.installKey("a", name + "-A"));
        b = getElement().addJsInitializer(
                ProbeBox.JS.installKey("b", name + "-B"));
    }

    public void replaceA() {
        a.remove();
        a = getElement().addJsInitializer(
                ProbeBox.JS.installKey("a", name + "-A2"));
    }

    public void removeB() {
        b.remove();
    }

    public void call(String key) {
        getElement().executeJs(ProbeJs.class).callKey(key);
    }
}
