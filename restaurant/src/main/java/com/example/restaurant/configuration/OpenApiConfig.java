package com.example.restaurant.configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Описание REST API для Swagger UI (/swagger-ui.html) и /v3/api-docs */
@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME = "basicAuth";

    @Bean
    public OpenAPI restaurantOpenApi(@Value("${app.version:1.0.0}") String version) {
        return new OpenAPI()
                .info(new Info()
                        .title("Вкус Италии — REST API")
                        .version(version)
                        .description("""
                                Информационно-справочная система сети ресторанов «Вкус Италии».
                                Справочник ресторанов, поиск свободных столиков, бронирование,
                                обработка броней администратором и статистика.
                                Тот же функционал доступен через веб-интерфейс сайта; API
                                используется внешними клиентами и для проверки в Swagger.

                                Авторизация — HTTP Basic (кнопка **Authorize**). Тестовые учётные записи:
                                `guest` (гость) и `admin` (администратор)."""))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")
                                .description("Логин и пароль пользователя системы")));
    }
}
