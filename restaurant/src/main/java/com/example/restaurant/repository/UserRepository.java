package com.example.restaurant.repository;

import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

// работа с таблицей пользователей
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByLogin(String login);

    boolean existsByLogin(String login);

    List<User> findByRole(Role role);

    List<User> findByFullNameContainingIgnoreCase(String fullName);
}
