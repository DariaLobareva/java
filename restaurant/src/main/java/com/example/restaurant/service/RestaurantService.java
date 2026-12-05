package com.example.restaurant.service;

import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.repository.RestaurantRepository;
import com.example.restaurant.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class RestaurantService {

    /** Допустимые поля сортировки списка ресторанов */
    public static final Set<String> SORT_FIELDS = Set.of("name", "city", "rating");

    /** Результат поиска: рестораны, их рейтинги и фактически применённая сортировка */
    public record SearchResult(List<Restaurant> restaurants, Map<Long, Double> ratings, String sort) {
    }

    private final RestaurantRepository restaurantRepository;
    private final ReviewRepository reviewRepository;

    public List<Restaurant> findAll(String search, String sortField, String direction) {
        Sort sort = Sort.by(
                "desc".equalsIgnoreCase(direction) ? Sort.Direction.DESC : Sort.Direction.ASC,
                sortField == null || sortField.isBlank() ? "name" : sortField);

        if (search == null || search.isBlank()) {
            return restaurantRepository.findAll(sort);
        }
        return restaurantRepository
                .findByNameContainingIgnoreCaseOrCityContainingIgnoreCaseOrThemeContainingIgnoreCase(
                        search, search, search, sort);
    }

    /**
     * Поиск ресторанов по названию, городу или тематике с сортировкой по name, city или rating.
     * Неизвестное поле сортировки заменяется на name. Рейтинг не хранится в таблице,
     * поэтому сортировка по нему выполняется здесь.
     */
    public SearchResult search(String search, String sort, String dir) {
        String field = SORT_FIELDS.contains(sort) ? sort : "name";
        String dbSort = field.equals("rating") ? "name" : field;
        List<Restaurant> restaurants = findAll(search, dbSort, dir);

        Map<Long, Double> ratings = new HashMap<>();
        for (Restaurant r : restaurants) {
            ratings.put(r.getId(), averageRating(r.getId()));
        }
        if (field.equals("rating")) {
            Comparator<Restaurant> byRating = Comparator.comparing(r -> ratings.get(r.getId()));
            restaurants = restaurants.stream()
                    .sorted("desc".equalsIgnoreCase(dir) ? byRating.reversed() : byRating)
                    .toList();
        }
        return new SearchResult(restaurants, ratings, field);
    }

    public Restaurant findById(Long id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ресторан с id " + id + " не найден"));
    }

    @Transactional
    public Restaurant save(Restaurant restaurant) {
        if (restaurant.getOpenTime() != null && restaurant.getCloseTime() != null
                && !restaurant.getOpenTime().isBefore(restaurant.getCloseTime())) {
            throw new IllegalArgumentException("Время открытия должно быть раньше времени закрытия");
        }
        boolean isNew = restaurant.getId() == null;
        Restaurant saved = restaurantRepository.save(restaurant);
        log.info("Ресторан id={} «{}» {}", saved.getId(), saved.getName(), isNew ? "создан" : "изменён");
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Restaurant restaurant = findById(id);
        restaurantRepository.delete(restaurant);
        restaurantRepository.flush();
        log.info("Ресторан id={} «{}» удалён", id, restaurant.getName());
    }

    public Double averageRating(Long restaurantId) {
        Double avg = reviewRepository.averageRating(restaurantId);
        return avg == null ? 0.0 : Math.round(avg * 10) / 10.0;
    }
}