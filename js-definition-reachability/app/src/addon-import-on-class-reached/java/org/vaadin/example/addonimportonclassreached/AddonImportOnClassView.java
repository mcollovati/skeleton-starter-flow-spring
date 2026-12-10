package org.vaadin.example.addonimportonclassreached;

import com.acme.addon.MisplacedImport;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/**
 * Uses {@link MisplacedImport} of the add-on, a class with
 * {@code @JsDefinitionImport}. The build must stop on it (vaadin/flow#27568).
 * Added by the {@code addon-import-on-class-reached} profile; install the
 * add-on with its {@code import-on-class} profile.
 */
@Route("addon-import-on-class-reached")
public class AddonImportOnClassView extends Div {

    public AddonImportOnClassView() {
        setText(new MisplacedImport().toString());
    }
}
