package com.canals.ordermanagement.application.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.datasource")
public record JdbcConnectionProperties(
        String host,
        Integer port,
        String database,
        String username,
        String password,
        String driverClassName) {
}
