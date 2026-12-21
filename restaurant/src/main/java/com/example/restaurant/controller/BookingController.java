package com.example.restaurant.controller;

import com.example.restaurant.dto.BookingForm;
import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.User;
import com.example.restaurant.model.Zone;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.TableService;
import com.example.restaurant.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// бронирование на сайте: поиск столиков, заявка, мои брони и обработка броней админом
@Slf4j
@Controller
@RequiredArgsConstructor
public class BookingController {
    private final BookingService bookingService;
    private final RestaurantService restaurantService;
    private final TableService tableService;
    private final UserService userService;

    // шаг 1: пользователь вводит дату, время и гостей, показываем свободные столики
    @GetMapping("/bookings/new")
    public String bookingForm(@RequestParam Long restaurantId,
                              @RequestParam(required = false) Zone zone,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime start,
                              @RequestParam(required = false) @DateTimeFormat(pattern = "HH:mm") LocalTime end,
                              @RequestParam(required = false) Integer guests,
                              Model model) {
        BookingForm form = new BookingForm();
        form.setBookingDate(date);
        form.setStartTime(start);
        form.setEndTime(end);
        form.setGuestsCount(guests);
        model.addAttribute("form", form);
        fillBookingPage(restaurantId, zone, form, model);
        return "booking-form";
    }

    // шаг 2: создаём бронь на выбранный столик
    @PostMapping("/bookings")
    public String createBooking(@RequestParam Long restaurantId,
                                @RequestParam(required = false) Zone zone,
                                @Valid @ModelAttribute("form") BookingForm form,
                                BindingResult result,
                                Principal principal,
                                Model model,
                                RedirectAttributes redirect) {
        if (result.hasErrors()) {
            fillBookingPage(restaurantId, zone, form, model);
            return "booking-form";
        }
        try {
            User user = userService.findByLogin(principal.getName());
            bookingService.create(user, form.getTableId(), form.getBookingDate(), form.getStartTime(),
                    form.getEndTime(), form.getGuestsCount(), form.getComment());
        } catch (BookingException e) {
            log.warn("Бронь не создана для '{}': {}", principal.getName(), e.getMessage());
            model.addAttribute("error", e.getMessage());
            fillBookingPage(restaurantId, zone, form, model);
            return "booking-form";
        }
        // сообщение покажется один раз на следующей странице
        redirect.addFlashAttribute("success", "Заявка на бронирование отправлена. " +
                "Ожидайте подтверждения.");
        return "redirect:/bookings/my";
    }

    @GetMapping("/bookings/my")
    public String myBookings(@RequestParam(required = false) BookingStatus status,
                             Principal principal, Model model) {
        User user = userService.findByLogin(principal.getName());
        model.addAttribute("bookings", bookingService.findByUser(user.getId(), status));
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("status", status);
        return "my-bookings";
    }

    @PostMapping("/bookings/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        try {
            bookingService.cancel(id, userService.findByLogin(principal.getName()));
            redirect.addFlashAttribute("success", "Бронирование отменено");
        } catch (BookingException e) {
            log.warn("Бронь id={} не отменена пользователем '{}': {}", id, principal.getName(), e.getMessage());
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/bookings/my";
    }

    @GetMapping("/admin/bookings")
    public String adminBookings(@RequestParam(required = false) Long restaurantId,
                                @RequestParam(required = false) BookingStatus status,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                @RequestParam(required = false) String guest,
                                @RequestParam(defaultValue = "date") String sort,
                                @RequestParam(defaultValue = "desc") String dir,
                                Model model) {
        List<Booking> bookings = bookingService.search(restaurantId, status, date, guest, sort, dir);

        model.addAttribute("bookings", bookings);
        model.addAttribute("restaurants", restaurantService.findAll(null, "name", "asc"));
        model.addAttribute("statuses", BookingStatus.values());
        model.addAttribute("restaurantId", restaurantId);
        model.addAttribute("status", status);
        model.addAttribute("date", date);
        model.addAttribute("guest", guest);
        model.addAttribute("sort", sort);
        model.addAttribute("dir", dir);
        if (bookings.isEmpty()) {
            model.addAttribute("info", "Бронирований по заданным условиям нет");
        }
        return "admin-bookings";
    }

    @PostMapping("/admin/bookings/{id}/confirm")
    public String confirm(@PathVariable Long id, RedirectAttributes redirect) {
        return adminAction(redirect, "Бронирование подтверждено", () -> bookingService.confirm(id));
    }

    @PostMapping("/admin/bookings/{id}/reject")
    public String reject(@PathVariable Long id, @RequestParam(required = false) String reason,
                         RedirectAttributes redirect) {
        return adminAction(redirect, "Бронирование отклонено", () -> bookingService.reject(id, reason));
    }

    @PostMapping("/admin/bookings/{id}/complete")
    public String complete(@PathVariable Long id, RedirectAttributes redirect) {
        return adminAction(redirect, "Визит отмечен как завершённый", () -> bookingService.complete(id));
    }

    // общий код для кнопок админа: выполнить действие и показать результат
    private String adminAction(RedirectAttributes redirect, String successMessage, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("success", successMessage);
        } catch (BookingException e) {
            log.warn("Действие администратора с бронью не выполнено: {}", e.getMessage());
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/bookings";
    }

    // время для выпадающих списков: с открытия до закрытия через каждые полчаса
    static List<LocalTime> timeSlots(Restaurant restaurant) {
        LocalTime open = Objects.requireNonNullElse(restaurant.getOpenTime(), LocalTime.of(10, 0));
        LocalTime close = Objects.requireNonNullElse(restaurant.getCloseTime(), LocalTime.of(23, 0));
        List<LocalTime> slots = new ArrayList<>();
        for (int m = open.toSecondOfDay() / 60; m <= close.toSecondOfDay() / 60; m += 30) {
            slots.add(LocalTime.ofSecondOfDay(m * 60L));
        }
        return slots;
    }

    // заполняет страницу бронирования, а если все поля введены, ищет свободные столики
    private void fillBookingPage(Long restaurantId, Zone zone, BookingForm form, Model model) {
        Restaurant restaurant = restaurantService.findById(restaurantId);
        model.addAttribute("restaurant", restaurant);
        model.addAttribute("zones", tableService.findZones(restaurantId));
        model.addAttribute("zone", zone);
        model.addAttribute("timeSlots", timeSlots(restaurant));

        LocalDate date = form.getBookingDate();
        LocalTime start = form.getStartTime();
        LocalTime end = form.getEndTime();
        Integer guests = form.getGuestsCount();

        if (date == null || start == null || end == null || guests == null) {
            return;
        }
        List<RestaurantTable> tables;
        try {
            tables = tableService.findAvailable(restaurantId, zone, date, start, end, guests);
        } catch (BookingException e) {
            model.addAttribute("error", e.getMessage());
            return;
        }
        model.addAttribute("availableTables", tables);
        model.addAttribute("searched", true);
        if (tables.isEmpty()) {
            model.addAttribute("info", "На это время нет свободных мест. Попробуйте другое время или зону.");
        }
    }
}
