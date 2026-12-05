package com.example.restaurant.configuration;

import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import com.example.restaurant.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class AppInitializerTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void createsAdminAndGuestWithEncodedPasswords(CapturedOutput output) {
        when(passwordEncoder.encode(any())).thenAnswer(inv -> "ENC(" + inv.getArgument(0) + ")");
        new AppInitializer(userRepository, passwordEncoder, "admin-pass", "guest-pass").run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(captor.capture());
        User admin = captor.getAllValues().get(0);
        User guest = captor.getAllValues().get(1);
        assertThat(admin.getLogin()).isEqualTo("admin");
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.getPassword()).isEqualTo("ENC(admin-pass)");
        assertThat(guest.getLogin()).isEqualTo("guest");
        assertThat(guest.getRole()).isEqualTo(Role.GUEST);
        assertThat(output).contains("Создана стартовая учётная запись 'admin'")
                .doesNotContain("admin-pass").doesNotContain("guest-pass");
    }

    @Test
    void skipsExistingUsers() {
        when(userRepository.existsByLogin(any())).thenReturn(true);
        new AppInitializer(userRepository, passwordEncoder, "admin-pass", "guest-pass").run();
        verify(userRepository, never()).save(any());
    }

    @Test
    void doesNotCreateAdminWithoutPassword(CapturedOutput output) {
        new AppInitializer(userRepository, passwordEncoder, "", null).run();
        verify(userRepository, never()).save(any());
        assertThat(output).contains("APP_ADMIN_PASSWORD").contains("APP_GUEST_PASSWORD");
    }
}
