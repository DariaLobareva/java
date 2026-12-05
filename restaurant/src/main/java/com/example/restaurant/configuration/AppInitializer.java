package com.example.restaurant.configuration;

import com.example.restaurant.model.*;
import com.example.restaurant.repository.RestaurantRepository;
import com.example.restaurant.repository.RestaurantTableRepository;
import com.example.restaurant.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;

@Component
@RequiredArgsConstructor
public class AppInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RestaurantRepository restaurantRepository;
    private final RestaurantTableRepository tableRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        // Если данные уже есть — ничего не делаем
        if (userRepository.count() > 0) {
            return;
        }

        createUser("admin", "admin123", "Администратор системы", Role.ADMIN);
        createUser("guest", "guest123", "Петров Игорь Олегович", Role.GUEST);

        // ===== Мама в Риме: зал на 1 и 2 этаже =====
        Restaurant r1 = createRestaurant("Мама в Риме", "Как дома. Только в Риме",
                "Уютный семейный ресторан с домашней итальянской кухней и залами на двух этажах.",
                "ул. Тверская, 10", "+7 (495) 111-11-11",
                "/images/restaurant1.jpg", "/images/menu1.jpg");
        createTable(r1, 1, 2, Zone.FLOOR_1);
        createTable(r1, 2, 4, Zone.FLOOR_1);
        createTable(r1, 3, 4, Zone.FLOOR_1);
        createTable(r1, 4, 6, Zone.FLOOR_1);
        createTable(r1, 5, 2, Zone.FLOOR_2);
        createTable(r1, 6, 4, Zone.FLOOR_2);
        createTable(r1, 7, 8, Zone.FLOOR_2);

        // ===== Папа в Милане: зал + веранда =====
        Restaurant r2 = createRestaurant("Папа в Милане", "Вкус большого итальянского города",
                "Атмосферный ресторан с основным залом и летней верандой.",
                "Пятницкая ул., 25", "+7 (495) 222-22-22",
                "/images/restaurant2.jpg", "/images/menu2.jpg");
        createTable(r2, 1, 2, Zone.HALL);
        createTable(r2, 2, 4, Zone.HALL);
        createTable(r2, 3, 6, Zone.HALL);
        createTable(r2, 4, 2, Zone.VERANDA);
        createTable(r2, 5, 4, Zone.VERANDA);
        createTable(r2, 6, 4, Zone.VERANDA);

        // ===== Ресторан 3: зал + комната с PS5 (название и фото — позже) =====
        Restaurant r3 = createRestaurant("Ресторан 3", "Ресторан с игровой комнатой",
                "Ресторан с залом и отдельной комнатой с PS5 для компании.",
                "ул. Арбат, 5", "+7 (495) 333-33-33",
                "/images/restaurant3.jpg", "/images/menu3.jpg");
        createTable(r3, 1, 2, Zone.HALL);
        createTable(r3, 2, 4, Zone.HALL);
        createTable(r3, 3, 4, Zone.HALL);
        createTable(r3, 4, 6, Zone.HALL);
        createTable(r3, 10, 8, Zone.PS5_ROOM);   // вся комната бронируется целиком

        System.out.println("=== Созданы тестовые данные: admin/admin123, guest/guest123, 3 ресторана ===");
    }

    private void createUser(String login, String password, String fullName, Role role) {
        User user = new User();
        user.setLogin(login);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setRole(role);
        userRepository.save(user);
    }

    private Restaurant createRestaurant(String name, String theme, String description, String address,
                                        String phone, String imageUrl, String menuImageUrl) {
        Restaurant r = new Restaurant();
        r.setName(name);
        r.setTheme(theme);
        r.setDescription(description);
        r.setCity("Москва");
        r.setAddress(address);
        r.setPhone(phone);
        r.setOpenTime(LocalTime.of(10, 0));
        r.setCloseTime(LocalTime.of(23, 0));
        r.setImageUrl(imageUrl);
        r.setMenuImageUrl(menuImageUrl);
        return restaurantRepository.save(r);
    }

    private void createTable(Restaurant restaurant, int number, int seats, Zone zone) {
        RestaurantTable table = new RestaurantTable();
        table.setRestaurant(restaurant);
        table.setNumber(number);
        table.setSeats(seats);
        table.setZone(zone);
        tableRepository.save(table);
    }
}