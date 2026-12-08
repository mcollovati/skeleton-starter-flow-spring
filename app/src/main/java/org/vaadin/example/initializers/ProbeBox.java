package org.vaadin.example.initializers;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.shared.Registration;

/**
 * A box whose connector is installed by a module initializer.
 */
public class ProbeBox extends Div {

    public enum Kind {
        INSTALL, LATER, BAD
    }

    private final String label;
    private Registration registration;

    public ProbeBox(String label, Kind kind) {
        this(label, kind, false);
    }

    /**
     * @param callFirst
     *            makes an element call before the initializer is added
     */
    public ProbeBox(String label, Kind kind, boolean callFirst) {
        super(label);
        this.label = label;
        if (callFirst) {
            call();
        }
        registration = addInitializer(label, kind);
    }

    private Registration addInitializer(String initializerLabel, Kind kind) {
        return getElement().addJsInitializer(ProbeConnector.class,
                (connector, element) -> {
                    switch (kind) {
                    case INSTALL -> connector.install(element,
                            initializerLabel);
                    case LATER -> connector.installLater(element,
                            initializerLabel);
                    case BAD -> connector.installBad(element,
                            initializerLabel);
                    }
                });
    }

    public void call() {
        getElement().executeJs(ProbeJs.class).call(label);
    }

    public void removeInitializer() {
        registration.remove();
    }

    /**
     * Removes the initializer and adds another one, which logs the given
     * label.
     */
    public void replaceInitializer(String newLabel) {
        registration.remove();
        registration = addInitializer(newLabel, Kind.INSTALL);
    }
}
