package org.vaadin.example.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinServlet;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.spring.security.RequestUtil;

/**
 * Public view. It shows the URL mapping that the security checks use, next to
 * the real mappings of the servlet that handles the request.
 */
@Route("")
@AnonymousAllowed
public class PublicView extends VerticalLayout {

    public PublicView(RequestUtil requestUtil) {
        setId("public-view");
        VaadinServlet servlet = VaadinServlet.getCurrent();
        Paragraph mapping = new Paragraph("Security uses "
                + requestUtil.getUrlMapping() + ", the servlet "
                + servlet.getServletName() + " is mapped to "
                + servlet.getServletContext()
                        .getServletRegistration(servlet.getServletName())
                        .getMappings());
        mapping.setId("mapping");
        Paragraph result = new Paragraph();
        result.setId("public-result");
        Button button = new Button("Server round trip",
                e -> result.setText("Round trip OK"));
        button.setId("public-button");
        add(new H1("Public view"), mapping, button, result,
                new Anchor("private", "Private view"),
                new Anchor("admin", "Admin view"));
    }
}
