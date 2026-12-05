package com.example.restaurant.configuration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Полный контекст приложения на H2 (профиль test): настоящие пользователи из AppInitializer,
 * настоящая проверка паролей BCrypt, Swagger/OpenAPI и события входа.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class SecurityAndSwaggerTest {

    // пароли из src/test/resources/application-test.properties
    private static final String GUEST_PASSWORD = "guest-test-pass";
    private static final String ADMIN_PASSWORD = "admin-test-pass";

    @Autowired
    private MockMvc mvc;

    @Test
    void openApiDescribesAllApiEndpointsInRussian() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value(containsString("Вкус Италии")))
                .andExpect(jsonPath("$.info.version").isNotEmpty())
                .andExpect(jsonPath("$.components.securitySchemes.basicAuth.scheme").value("basic"))
                .andExpect(jsonPath("$.paths", aMapWithSize(12)))
                .andExpect(jsonPath("$.paths['/api/restaurants/{id}/available-tables'].get.summary")
                        .value("Свободные столики"))
                .andExpect(jsonPath("$.paths['/api/bookings'].post.security[0].basicAuth").exists())
                .andExpect(jsonPath("$.paths['/api/admin/statistics'].get.tags[0]").value("Администрирование"))
                // HTML-контроллеры сайта в документацию не попадают
                .andExpect(jsonPath("$.paths['/restaurants']").doesNotExist());
    }

    @Test
    void swaggerUiIsPublic() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void healthEndpointIsPublicButOtherActuatorEndpointsAreNot() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/actuator/env").with(user("admin").roles("ADMIN"))).andExpect(status().isNotFound());
    }

    @Test
    void realHttpBasicAuthentication(CapturedOutput output) throws Exception {
        mvc.perform(get("/api/bookings/my").with(httpBasic("guest", GUEST_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        mvc.perform(get("/api/bookings/my").with(httpBasic("guest", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
        org.assertj.core.api.Assertions.assertThat(output.getOut())
                .contains("Неудачная попытка входа: логин 'guest'")
                .doesNotContain("wrong-password").doesNotContain(GUEST_PASSWORD);

        mvc.perform(get("/api/admin/statistics").with(httpBasic("guest", GUEST_PASSWORD)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/statistics").with(httpBasic("admin", ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(greaterThanOrEqualTo(2)));
    }

    @Test
    void apiHasNoCsrfButSiteHas() throws Exception {
        // API: POST без CSRF-токена доходит до контроллера (бронь не найдена → JSON 404)
        mvc.perform(post("/api/bookings/99999/cancel").with(httpBasic("guest", GUEST_PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        // сайт: POST без CSRF-токена отклоняется
        mvc.perform(post("/profile").with(user("guest")).param("fullName", "X"))
                .andExpect(status().isForbidden());
    }

    @Test
    void apiDoesNotCreateSession() throws Exception {
        mvc.perform(get("/api/bookings/my").with(httpBasic("guest", GUEST_PASSWORD)))
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_CONTEXT"));
    }

    @Test
    void unknownApiAddressAndWrongMethodAreJson() throws Exception {
        mvc.perform(get("/api/bookings/1/cancel").with(httpBasic("guest", GUEST_PASSWORD)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
        mvc.perform(get("/api/nothing-here").with(httpBasic("guest", GUEST_PASSWORD)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void formLoginAndLogout(CapturedOutput output) throws Exception {
        mvc.perform(formLogin("/login").user("admin").password(ADMIN_PASSWORD))
                .andExpect(authenticated().withUsername("admin").withRoles("ADMIN"))
                .andExpect(redirectedUrl("/"));
        org.assertj.core.api.Assertions.assertThat(output.getOut())
                .contains("Успешный вход пользователя 'admin' через форму")
                .doesNotContain(ADMIN_PASSWORD);

        mvc.perform(formLogin("/login").user("admin").password("nope"))
                .andExpect(unauthenticated())
                .andExpect(redirectedUrl("/login?error"));
    }

    @Test
    void sitePagesAccess() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/restaurants")).andExpect(status().isOk());
        mvc.perform(get("/about")).andExpect(status().isOk());
        mvc.perform(get("/css/style.css")).andExpect(status().isOk());
        mvc.perform(get("/bookings/my")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/statistics").with(user("guest").roles("GUEST"))).andExpect(status().isForbidden());
        mvc.perform(get("/no-such-page").with(user("guest"))).andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }
}
