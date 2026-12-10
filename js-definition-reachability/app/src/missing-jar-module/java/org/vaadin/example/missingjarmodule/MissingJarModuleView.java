package org.vaadin.example.missingjarmodule;

import com.acme.addon.BrokenBox;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.router.Route;

/**
 * Uses {@link BrokenBox}, whose definition imports a {@code ./} file that is
 * not in the add-on jar (vaadin/flow#27568). Added by the
 * {@code missing-jar-module} profile; the add-on must be installed with the
 * profile of the same name. The build must stop and name
 * {@code com.acme.addon.BrokenBox$BrokenBoxJs (method show)} and the module.
 */
@Route("missing-jar-module")
public class MissingJarModuleView extends Div {

    public MissingJarModuleView() {
        BrokenBox box = new BrokenBox("box");
        box.setId("box");
        NativeButton run = new NativeButton("Run", event -> box.js().show("x"));
        run.setId("run");
        add(run, box);
    }
}
