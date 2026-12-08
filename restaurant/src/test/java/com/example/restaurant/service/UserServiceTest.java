package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import com.example.restaurant.repository.UserRepository;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UserService userService;

    @Test
    void registerEncodesPasswordAndHidesPersonalDataInLog(CapturedOutput output) {
        when(userRepository.existsByLogin("ivan")).thenReturn(false);
        when(passwordEncoder.encode("secret1")).thenReturn("HASH");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(3L);
            return u;
        });

        User user = userService.register("ivan", "secret1", "Иван", "+7 (999) 123-45-67", "ivan@mail.ru");

        assertThat(user.getPassword()).isEqualTo("HASH");
        assertThat(user.getRole()).isEqualTo(Role.GUEST);
        assertThat(user.getPhone()).isEqualTo("+7 (999) 123-45-67");
        assertThat(output).contains("Зарегистрирован пользователь 'ivan'")
                .contains("***67").contains("i***@mail.ru")
                .doesNotContain("secret1").doesNotContain("123-45-67").doesNotContain("ivan@mail.ru");
    }

    @Test
    void registerRejectsDuplicateLogin() {
        when(userRepository.existsByLogin("guest")).thenReturn(true);
        assertThatThrownBy(() -> userService.register("guest", "secret1", "Гость", null, null))
                .isInstanceOf(BookingException.class).hasMessageContaining("уже существует");
    }

    @Test
    void registerRejectsShortOrMissingPassword() {
        assertThatThrownBy(() -> userService.register("ivan", "123", "Иван", null, null))
                .isInstanceOf(BookingException.class).hasMessageContaining("не короче 6");
        assertThatThrownBy(() -> userService.register("ivan", null, "Иван", null, null))
                .isInstanceOf(BookingException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void findersThrowNotFound() {
        when(userRepository.findByLogin("x")).thenReturn(Optional.empty());
        when(userRepository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> userService.findByLogin("x")).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> userService.findById(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void findAllWithAndWithoutSearch() {
        List<User> all = List.of(TestData.guest(), TestData.admin());
        when(userRepository.findAll()).thenReturn(all);
        when(userRepository.findByFullNameContainingIgnoreCase("Иван")).thenReturn(List.of(TestData.guest()));

        assertThat(userService.findAll(null)).hasSize(2);
        assertThat(userService.findAll(" ")).hasSize(2);
        assertThat(userService.findAll("Иван")).hasSize(1);
    }

    @Test
    void searchFiltersByRoleAndSortsByName() {
        User b = TestData.user(3L, "boris", com.example.restaurant.model.Role.GUEST);
        b.setFullName("борисов");
        User a = TestData.user(4L, "anna", com.example.restaurant.model.Role.GUEST);
        a.setFullName("Антонова");
        when(userRepository.findAll()).thenReturn(List.of(b, TestData.admin(), a));

        assertThat(userService.search(null, null)).extracting(User::getLogin)
                .containsExactly("anna", "boris", "admin");
        assertThat(userService.search("", com.example.restaurant.model.Role.ADMIN)).extracting(User::getLogin)
                .containsExactly("admin");
    }

    @Test
    void changeRole() {
        User guest = TestData.guest();
        when(userRepository.findById(2L)).thenReturn(Optional.of(guest));
        userService.changeRole(2L, Role.ADMIN);
        assertThat(guest.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void updateProfile() {
        User guest = TestData.guest();
        when(userRepository.findByLogin("guest")).thenReturn(Optional.of(guest));
        userService.updateProfile("guest", "Новое Имя", "8-800", "new@mail.ru");
        assertThat(guest.getFullName()).isEqualTo("Новое Имя");
        assertThat(guest.getPhone()).isEqualTo("8-800");
        assertThat(guest.getEmail()).isEqualTo("new@mail.ru");
    }

    @Test
    void deleteAndCount() {
        User guest = TestData.guest();
        when(userRepository.findById(2L)).thenReturn(Optional.of(guest));
        when(userRepository.count()).thenReturn(4L);

        userService.delete(2L);

        verify(userRepository).delete(guest);
        verify(userRepository).flush();
        assertThat(userService.count()).isEqualTo(4L);
    }
}
