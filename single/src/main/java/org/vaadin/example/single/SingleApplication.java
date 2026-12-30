package org.vaadin.example.single;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.vaadin.flow.component.page.AppShellConfigurator;

@SpringBootApplication
public class SingleApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(SingleApplication.class, args);
    }
}
