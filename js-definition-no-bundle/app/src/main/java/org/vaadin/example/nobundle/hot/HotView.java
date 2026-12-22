package org.vaadin.example.nobundle.hot;

import com.vaadin.flow.component.ComponentEvent;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.DomEvent;
import com.vaadin.flow.component.EventData;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.NativeButton;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;
import com.vaadin.flow.router.Route;

/**
 * Hotswap cases of vaadin/flow#28105, driven by scripts/hotswap-cases.sh with
 * the dev loop. The script changes the "v1" texts below to "v2" (and H2 to a
 * dynamic import), applies the change, and checks what the page shows.
 * <p>
 * Keep each expression on one line: the script edits them with sed.
 */
@Route("hot")
public class HotView extends Div {

    // H1: JavaScript that can run as a string
    @JsDefinition
    public interface HotStringJs extends JsInvokers {
        @JsExpression("this.textContent = 'H1:v1';")
        void mark();
    }

    // H2: the script changes it to a dynamic import of a ./ path, which only
    // the build resolves
    @JsDefinition
    public interface HotImportJs extends JsInvokers {
        @JsExpression("this.textContent = 'H2:v1';")
        void mark();
    }

    // H4: an @EventData value
    @DomEvent("click")
    public static class HotClickEvent extends ComponentEvent<NativeButton> {
        private final String data;

        public HotClickEvent(NativeButton source, boolean fromClient,
                @EventData("'H4:v1'") String data) {
            super(source, fromClient);
            this.data = data;
        }

        public String getData() {
            return data;
        }
    }

    public HotView() {
        Div h1 = target("h1");
        Div h2 = target("h2");
        Div h4 = target("h4");
        add(button("h1", () -> h1.getElement()
                .executeJs(HotStringJs.class).mark()));
        add(button("h2", () -> h2.getElement()
                .executeJs(HotImportJs.class).mark()));
        NativeButton h4Run = new NativeButton("Run h4");
        h4Run.setId("h4-run");
        ComponentUtil.addListener(h4Run, HotClickEvent.class,
                event -> h4.setText(event.getData()));
        add(h4Run);
        add(h1, h2, h4);
    }

    private static Div target(String id) {
        Div div = new Div(id + ":not run");
        div.setId(id + "-target");
        return div;
    }

    private static NativeButton button(String id, Runnable action) {
        NativeButton button = new NativeButton("Run " + id,
                event -> action.run());
        button.setId(id + "-run");
        return button;
    }
}
