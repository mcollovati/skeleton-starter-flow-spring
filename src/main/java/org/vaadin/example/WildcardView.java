package org.vaadin.example;

import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.WildcardParameter;

/** Shows the path parameter it was opened with. */
@Route("wildcard")
public class WildcardView extends Div implements HasUrlParameter<String> {

    public WildcardView() {
        setId("wildcard-view");
    }

    @Override
    public void setParameter(BeforeEvent event,
            @WildcardParameter String parameter) {
        setText(parameter);
    }
}
