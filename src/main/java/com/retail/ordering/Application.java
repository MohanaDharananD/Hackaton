package com.retail.ordering;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the Online Retail Ordering System.
 *
 * <p>This Spring Boot application provides a RESTful backend for managing
 * products, users, shopping carts, and orders, secured with JWT authentication
 * and backed by MongoDB.</p>
 */
@SpringBootApplication
public class Application {

    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
