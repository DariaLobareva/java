package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.logging.LogMasker;
import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import com.example.restaurant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

// регистрация и управление пользователями
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User register(String login, String password, String fullName, String phone, String email) {
        if (userRepository.existsByLogin(login)) {
            throw new BookingException("Пользователь с логином «" + login + "» уже существует");
        }
        if (password == null || password.length() < 6) {
            throw new BookingException("Пароль должен быть не короче 6 символов");
        }
        User user = new User();
        user.setLogin(login);
        // пароль сохраняем только в виде хеша
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setEmail(email);
        // новый пользователь всегда обычный, админом его может сделать только админ
        user.setRole(Role.GUEST);
        User saved = userRepository.save(user);
        // телефон и email в логе скрываем
        log.info("Зарегистрирован пользователь '{}' (id={}, телефон {}, email {})",
                login, saved.getId(), LogMasker.phone(phone), LogMasker.email(email));
        return saved;
    }

    public User findByLogin(String login) {
        return userRepository.findByLogin(login)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id " + id + " не найден"));
    }

    public List<User> findAll(String search) {
        if (search == null || search.isBlank()) {
            return userRepository.findAll();
        }
        return userRepository.findByFullNameContainingIgnoreCase(search);
    }

    public List<User> search(String search, Role role) {
        return findAll(search).stream()
                .filter(u -> role == null || u.getRole() == role)
                .sorted(Comparator.comparing(User::getFullName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    // смена роли из админ-панели
    @Transactional
    public void changeRole(Long userId, Role role) {
        User user = findById(userId);
        Role oldRole = user.getRole();
        user.setRole(role);
        log.info("Роль пользователя '{}' (id={}) изменена: {} -> {}", user.getLogin(), userId, oldRole, role);
    }

    @Transactional
    public void updateProfile(String login, String fullName, String phone, String email) {
        User user = findByLogin(login);
        user.setFullName(fullName);
        user.setPhone(phone);
        user.setEmail(email);
        log.info("Пользователь '{}' обновил профиль (телефон {}, email {})",
                login, LogMasker.phone(phone), LogMasker.email(email));
    }

    @Transactional
    public void delete(Long id) {
        User user = findById(id);
        userRepository.delete(user);
        userRepository.flush();
        log.info("Пользователь '{}' (id={}) удалён", user.getLogin(), id);
    }

    public long count() {
        return userRepository.count();
    }
}
