package org.vaadin.example.initializers.lazy;

import org.vaadin.example.MainLayout;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route(value = "initializers-lazy", layout = MainLayout.class)
@AnonymousAllowed
public class LazyProbeView extends Div {

    public LazyProbeView() {
        add(new LazyProbe());
    }
}
