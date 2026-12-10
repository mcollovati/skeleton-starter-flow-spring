package org.vaadin.example.importonclassreached;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.Route;

/** Uses {@link ReachedImportOnClass}, so the bytecode scanner reaches it. */
@Route("import-on-class-reached")
public class ReachedImportOnClassView extends Div {

    public ReachedImportOnClassView() {
        setText(new ReachedImportOnClass().name());
    }
}
