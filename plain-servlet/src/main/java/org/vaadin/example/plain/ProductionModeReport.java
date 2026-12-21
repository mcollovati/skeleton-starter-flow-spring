package org.vaadin.example.plain;

import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.VaadinServletService;
import com.vaadin.flow.server.startup.ApplicationConfiguration;

/**
 * Prints the production mode that the application configuration and each
 * Vaadin servlet use, as lines that start with {@code REPRO}. Registered in
 * META-INF/services.
 */
public class ProductionModeReport implements VaadinServiceInitListener {

    @Override
    public void serviceInit(ServiceInitEvent event) {
        VaadinService service = event.getSource();
        boolean app = ApplicationConfiguration.get(service.getContext())
                .isProductionMode();
        boolean servlet = service.getDeploymentConfiguration()
                .isProductionMode();
        String name = service instanceof VaadinServletService servletService
                ? servletService.getServlet().getServletName()
                : service.getClass().getSimpleName();
        System.out.println("REPRO app productionMode=" + app);
        System.out.println(
                "REPRO servlet " + name + " productionMode=" + servlet);
    }
}
