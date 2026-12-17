package org.vaadin.example.nobundle.seed;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/**
 * Profile seed: the route of a build without the add-on, so that the bundle
 * it makes lacks the add-on's JavaScript.
 */
@Route("")
public class SeedView extends Div {

    public SeedView() {
        setId("seed");
        setText("Seed build without the add-on");
    }
}
