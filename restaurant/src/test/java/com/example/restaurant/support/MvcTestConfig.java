package com.example.restaurant.support;

import com.example.restaurant.configuration.ApiSecurityHandlers;
import com.example.restaurant.configuration.SecurityConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;

/** Для @WebMvcTest: подключает настоящую конфигурацию безопасности приложения */
@TestConfiguration
@Import({SecurityConfiguration.class, ApiSecurityHandlers.class})
public class MvcTestConfig {
}
