package com.example.restaurant.repository;

import com.example.restaurant.model.Restaurant;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    List<Restaurant> findByNameContainingIgnoreCaseOrCityContainingIgnoreCaseOrCuisineContainingIgnoreCaseOrThemeContainingIgnoreCase(
            String name, String city, String cuisine, String theme, Sort sort);
}