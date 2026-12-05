package com.example.restaurant.controller;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.Zone;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.TableService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Управление столиками — только администратор */
@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/admin")
public class TableController {

    private final TableService tableService;
    private final RestaurantService restaurantService;

    @GetMapping("/restaurants/{restaurantId}/tables")
    public String tables(@PathVariable Long restaurantId, Model model) {
        model.addAttribute("restaurant", restaurantService.findById(restaurantId));
        model.addAttribute("tables", tableService.findByRestaurant(restaurantId));
        model.addAttribute("zones", Zone.values());
        return "tables";
    }

    @GetMapping("/tables/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        RestaurantTable table = tableService.findById(id);
        model.addAttribute("table", table);
        model.addAttribute("restaurant", table.getRestaurant());
        model.addAttribute("zones", Zone.values());
        return "table-form";
    }

    /** Добавление (id пустой) и редактирование (id указан) столика */
    @PostMapping("/tables/save")
    public String save(@RequestParam Long restaurantId,
                       @RequestParam(required = false) Long id,
                       @RequestParam(required = false) Integer number,
                       @RequestParam(required = false) Integer seats,
                       @RequestParam(required = false) Zone zone,
                       @RequestParam(defaultValue = "false") boolean active,
                       RedirectAttributes redirect) {
        Restaurant restaurant = restaurantService.findById(restaurantId);

        if (number == null || number < 1) {
            log.warn("Столик не сохранён: некорректный номер {}", number);
            redirect.addFlashAttribute("error", "Укажите номер столика (положительное число)");
            return "redirect:/admin/restaurants/" + restaurantId + "/tables";
        }

        RestaurantTable table = (id == null) ? new RestaurantTable() : tableService.findById(id);
        table.setRestaurant(restaurant);
        table.setNumber(number);
        table.setSeats(seats);
        table.setZone(zone);
        table.setActive(id == null || active);   // новый столик сразу доступен

        try {
            tableService.save(table);
            redirect.addFlashAttribute("success", "Столик №" + number + " сохранён");
        } catch (BookingException e) {
            log.warn("Столик не сохранён: {}", e.getMessage());
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/restaurants/" + restaurantId + "/tables";
    }

    @PostMapping("/tables/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        RestaurantTable table = tableService.findById(id);
        Long restaurantId = table.getRestaurant().getId();
        try {
            tableService.delete(id);
            redirect.addFlashAttribute("success", "Столик удалён");
        } catch (DataIntegrityViolationException e) {
            log.warn("Не удалось удалить столик id={}: на него есть брони", id);
            redirect.addFlashAttribute("error",
                    "Нельзя удалить столик, на который есть брони. Сделайте его недоступным.");
        }
        return "redirect:/admin/restaurants/" + restaurantId + "/tables";
    }
}