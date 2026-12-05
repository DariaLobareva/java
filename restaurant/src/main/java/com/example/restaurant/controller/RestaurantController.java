package com.example.restaurant.controller;

import com.example.restaurant.model.Restaurant;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.ReviewService;
import com.example.restaurant.service.TableService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Controller
@RequiredArgsConstructor
public class RestaurantController {

    private static final Set<String> SORT_FIELDS = Set.of("name", "city", "rating");

    private final RestaurantService restaurantService;
    private final TableService tableService;
    private final ReviewService reviewService;

    // ===== Доступно всем, даже без входа =====

    /** Список ресторанов с поиском и сортировкой */
    @GetMapping("/restaurants")
    public String list(@RequestParam(required = false) String search,
                       @RequestParam(defaultValue = "name") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {
        if (!SORT_FIELDS.contains(sort)) {
            sort = "name";
        }
        String dbSort = sort.equals("rating") ? "name" : sort;
        List<Restaurant> restaurants = restaurantService.findAll(search, dbSort, dir);

        Map<Long, Double> ratings = new HashMap<>();
        for (Restaurant r : restaurants) {
            ratings.put(r.getId(), restaurantService.averageRating(r.getId()));
        }
        // рейтинг не хранится в таблице, поэтому сортируем по нему здесь
        if (sort.equals("rating")) {
            Comparator<Restaurant> byRating = Comparator.comparing(r -> ratings.get(r.getId()));
            restaurants = restaurants.stream()
                    .sorted("desc".equalsIgnoreCase(dir) ? byRating.reversed() : byRating)
                    .toList();
        }

        model.addAttribute("restaurants", restaurants);
        model.addAttribute("ratings", ratings);
        model.addAttribute("search", search);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        if (restaurants.isEmpty() && search != null && !search.isBlank()) {
            model.addAttribute("info", "По запросу «" + search + "» ничего не найдено");
        }
        return "restaurants";
    }

    /** Страница ресторана: информация, меню (фото), зоны, столики, отзывы */
    @GetMapping("/restaurants/{id}")
    public String details(@PathVariable Long id, Model model) {
        model.addAttribute("restaurant", restaurantService.findById(id));
        model.addAttribute("zones", tableService.findZones(id));
        model.addAttribute("tables", tableService.findByRestaurant(id));
        model.addAttribute("reviews", reviewService.findByRestaurant(id));
        model.addAttribute("rating", restaurantService.averageRating(id));
        return "restaurant-details";
    }

    // ===== Управление ресторанами (только администратор) =====

    @GetMapping("/admin/restaurants/new")
    public String createForm(Model model) {
        model.addAttribute("restaurant", new Restaurant());
        return "restaurant-form";
    }

    @GetMapping("/admin/restaurants/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("restaurant", restaurantService.findById(id));
        return "restaurant-form";
    }

    @PostMapping("/admin/restaurants/save")
    public String save(@ModelAttribute("restaurant") Restaurant restaurant,
                       Model model,
                       RedirectAttributes redirect) {
        if (isBlank(restaurant.getName()) || isBlank(restaurant.getCity()) || isBlank(restaurant.getAddress())) {
            log.warn("Ресторан не сохранён: не заполнены обязательные поля");
            model.addAttribute("error", "Заполните название, город и адрес");
            return "restaurant-form";
        }
        try {
            restaurantService.save(restaurant);
        } catch (IllegalArgumentException e) {
            log.warn("Ресторан не сохранён: {}", e.getMessage());
            model.addAttribute("error", e.getMessage());
            return "restaurant-form";
        }
        redirect.addFlashAttribute("success", "Ресторан «" + restaurant.getName() + "» сохранён");
        return "redirect:/restaurants";
    }

    @PostMapping("/admin/restaurants/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            restaurantService.delete(id);
            redirect.addFlashAttribute("success", "Ресторан удалён");
        } catch (DataIntegrityViolationException e) {
            log.warn("Не удалось удалить ресторан id={}: у него есть столики", id);
            redirect.addFlashAttribute("error",
                    "Нельзя удалить ресторан, у которого есть столики. Сначала удалите столики.");
        }
        return "redirect:/restaurants";
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}