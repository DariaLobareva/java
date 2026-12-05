package com.example.restaurant.repository;

import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.Zone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RestaurantTableRepository extends JpaRepository<RestaurantTable, Long> {

    List<RestaurantTable> findByRestaurantIdOrderByNumber(Long restaurantId);

    List<RestaurantTable> findByRestaurantIdAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
            Long restaurantId, Integer guests);

    List<RestaurantTable> findByRestaurantIdAndZoneAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
            Long restaurantId, Zone zone, Integer guests);

    boolean existsByRestaurantIdAndNumber(Long restaurantId, Integer number);

    boolean existsByRestaurantIdAndNumberAndIdNot(Long restaurantId, Integer number, Long id);

    /** Какие зоны есть в ресторане */
    @Query("SELECT DISTINCT t.zone FROM RestaurantTable t WHERE t.restaurant.id = :restaurantId")
    List<Zone> findZonesByRestaurantId(@Param("restaurantId") Long restaurantId);
}