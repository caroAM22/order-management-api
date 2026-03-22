package com.canals.ordermanagement.application;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

@SpringBootApplication(scanBasePackages = "com.canals.ordermanagement")
@ConfigurationPropertiesScan(basePackages = "com.canals.ordermanagement")
@EnableR2dbcRepositories(basePackages = "com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.repositories")
public class OrderManagementApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderManagementApplication.class, args);
    }
}
