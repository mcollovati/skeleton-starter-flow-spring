package org.vaadin.example;

import jakarta.servlet.ServletRegistration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.ServletContextInitializer;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.vaadin.flow.spring.SpringServlet;

/**
 * Profile {@code two-servlets}: a second Vaadin servlet at {@code /second/*},
 * next to the one that Vaadin registers.
 * <p>
 * It is added with a {@link ServletContextInitializer}, not with a
 * {@code ServletRegistrationBean<SpringServlet>} bean: such a bean replaces
 * the servlet that Vaadin registers ({@code @ConditionalOnMissingBean}).
 * <p>
 * With vaadin/flow#27805 the security checks use the first Vaadin servlet
 * that is initialized. Vaadin's servlet has load-on-startup 1; this one has 2
 * by default. Start the app with {@code --second.load-on-startup=0} to
 * initialize this one first.
 */
@Configuration
@Profile("two-servlets")
public class TwoServletsConfig {

    @Bean
    public ServletContextInitializer secondVaadinServlet(
            ApplicationContext context,
            @Value("${second.load-on-startup:2}") int loadOnStartup) {
        return servletContext -> {
            ServletRegistration.Dynamic registration = servletContext
                    .addServlet("secondVaadinServlet",
                            new SpringServlet(context, false));
            registration.addMapping("/second/*");
            registration.setLoadOnStartup(loadOnStartup);
            registration.setAsyncSupported(true);
        };
    }
}
