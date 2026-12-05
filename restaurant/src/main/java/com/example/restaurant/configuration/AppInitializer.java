package com.example.restaurant.configuration;

import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import com.example.restaurant.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Создаёт стартовые учётные записи admin и guest, если их ещё нет.
 * Рестораны и столики создаются миграцией Flyway (V2__seed_data.sql).
 * Пароли не хранятся в SQL: они хешируются BCrypt при старте приложения.
 */
@Slf4j
@Component
public class AppInitializer implements CommandLineRunner {

    static final String ADMIN_LOGIN = "admin";
    static final String GUEST_LOGIN = "guest";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String guestPassword;

    public AppInitializer(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          @Value("${app.admin-password:}") String adminPassword,
                          @Value("${app.guest-password:}") String guestPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.guestPassword = guestPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        createIfMissing(ADMIN_LOGIN, adminPassword, "Администратор системы", Role.ADMIN, "APP_ADMIN_PASSWORD");
        createIfMissing(GUEST_LOGIN, guestPassword, "Петров Игорь Олегович", Role.GUEST, "APP_GUEST_PASSWORD");
    }

    private void createIfMissing(String login, String password, String fullName, Role role, String envName) {
        if (userRepository.existsByLogin(login)) {
            log.debug("Учётная запись '{}' уже существует — пропускаем создание", login);
            return;
        }
        if (password == null || password.isBlank()) {
            log.warn("Учётная запись '{}' не создана: не задан пароль (переменная окружения {})", login, envName);
            return;
        }
        User user = new User();
        user.setLogin(login);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setRole(role);
        userRepository.save(user);
        log.info("Создана стартовая учётная запись '{}' с ролью {}", login, role);
    }
}
