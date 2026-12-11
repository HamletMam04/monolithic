package com.restaurant.ordermanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the monolith. {@code @SpringBootApplication} turns on component scanning for this
 * package and all sub-packages, auto-configuration (Tomcat, JPA, H2, Jackson) and configuration
 * properties from {@code application.yml}.
 */
@SpringBootApplication
public class OrderManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderManagerApplication.class, args);
    }
}
