package org.vaadin.example;

import jakarta.servlet.MultipartConfigElement;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.vaadin.flow.function.DeploymentConfiguration;
import com.vaadin.flow.server.ServiceException;
import com.vaadin.flow.server.VaadinServletService;
import com.vaadin.flow.spring.RootMappedCondition;
import com.vaadin.flow.spring.SpringBootAutoConfiguration;
import com.vaadin.flow.spring.SpringServlet;
import com.vaadin.flow.spring.VaadinConfigurationProperties;

/**
 * The documented way to customize the Vaadin servlet in a Spring Boot app:
 * the app declares its own {@code ServletRegistrationBean} with a
 * {@link SpringServlet} subclass, and Vaadin's own registration backs off. See
 * https://vaadin.com/docs/latest/flow/integrations/spring/configuration#customizing-vaadin-servlet-and-service
 * <p>
 * Profile {@code custom-servlet}: exactly as in the documentation, the bean is
 * a {@code ServletRegistrationBean<SpringServlet>}.
 */
public class CustomServletConfig {

    @Configuration
    @Profile("custom-servlet")
    public static class AsDocumented {

        @Bean
        public ServletRegistrationBean<SpringServlet> servletRegistrationBean(
                ApplicationContext context,
                ObjectProvider<MultipartConfigElement> multipartConfig,
                VaadinConfigurationProperties configurationProperties) {
            boolean rootMapping = RootMappedCondition
                    .isRootMapping(configurationProperties.getUrlMapping());
            return SpringBootAutoConfiguration.configureServletRegistrationBean(
                    multipartConfig, configurationProperties,
                    new OverriddenSpringServlet(context, rootMapping));
        }
    }

    /**
     * The customized servlet. The public view shows its class name.
     */
    public static class OverriddenSpringServlet extends SpringServlet {

        public OverriddenSpringServlet(ApplicationContext context,
                boolean rootMapping) {
            super(context, rootMapping);
        }

        @Override
        protected VaadinServletService createServletService(
                DeploymentConfiguration deploymentConfiguration)
                throws ServiceException {
            return super.createServletService(deploymentConfiguration);
        }
    }
}
