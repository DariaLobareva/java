package com.example.restaurant.repository;

import com.example.restaurant.model.Restaurant;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {
    // поиск по части названия, города или слогана без учёта регистра
    List<Restaurant> findByNameContainingIgnoreCaseOrCityContainingIgnoreCaseOrThemeContainingIgnoreCase(
            String name, String city, String theme, Sort sort);
}
