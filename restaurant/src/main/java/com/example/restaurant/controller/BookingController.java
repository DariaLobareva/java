package com.example.restaurant.controller;

import com.example.restaurant.dto.BookingForm;
import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.model.Restaurant;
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
import java.util.Comparator;
import java.util.List;

@Slf4j
@Controller
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;
    private final RestaurantService restaurantService;
    private final TableService tableService;
    private final UserService userService;

    // ===================== Пользователь (нужен вход) =====================

    /**
     * Шаг 1: пользователь выбирает зону, дату, время и число гостей.
     * Шаг 2: если всё указано, показываем свободные столики.
     */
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

    /** Шаг 3: пользователь выбрал столик и отправил бронь */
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
        redirect.addFlashAttribute("success", "Заявка на бронирование отправлена. Ожидайте подтверждения.");
        return "redirect:/bookings/my";
    }

    /** Мои бронирования */
    @GetMapping("/bookings/my")
    public String myBookings(@RequestParam(required = false) BookingStatus status,
                             Principal principal, Model model) {
        User user = userService.findByLogin(principal.getName());
        List<Booking> bookings = bookingService.findByUser(user.getId());
        if (status != null) {
            bookings = bookings.stream().filter(b -> b.getStatus() == status).toList();
        }
        model.addAttribute("bookings", bookings);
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

    // ===================== Администратор =====================

    /** Все бронирования всех ресторанов с фильтрами и сортировкой */
    @GetMapping("/admin/bookings")
    public String adminBookings(@RequestParam(required = false) Long restaurantId,
                                @RequestParam(required = false) BookingStatus status,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                @RequestParam(required = false) String guest,
                                @RequestParam(defaultValue = "date") String sort,
                                @RequestParam(defaultValue = "desc") String dir,
                                Model model) {
        List<Booking> bookings = (restaurantId == null)
                ? bookingService.findAll()
                : bookingService.findByRestaurant(restaurantId);

        // фильтры
        if (status != null) {
            bookings = bookings.stream().filter(b -> b.getStatus() == status).toList();
        }
        if (date != null) {
            bookings = bookings.stream().filter(b -> b.getBookingDate().equals(date)).toList();
        }
        if (guest != null && !guest.isBlank()) {
            String q = guest.toLowerCase();
            bookings = bookings.stream()
                    .filter(b -> b.getUser().getFullName().toLowerCase().contains(q)
                            || b.getUser().getLogin().toLowerCase().contains(q))
                    .toList();
        }

        // сортировка
        Comparator<Booking> comparator = switch (sort) {
            case "guests" -> Comparator.comparing(Booking::getGuestsCount);
            case "created" -> Comparator.comparing(Booking::getCreatedAt);
            case "guest" -> Comparator.comparing(b -> b.getUser().getFullName());
            case "restaurant" -> Comparator.comparing(b -> b.getTable().getRestaurant().getName());
            default -> Comparator.comparing(Booking::getBookingDate).thenComparing(Booking::getStartTime);
        };
        if ("desc".equalsIgnoreCase(dir)) {
            comparator = comparator.reversed();
        }
        bookings = bookings.stream().sorted(comparator).toList();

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

    // ===================== Вспомогательные методы =====================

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

    /** Данные для страницы бронирования: ресторан, его зоны и свободные столики */
    private void fillBookingPage(Long restaurantId, Zone zone, BookingForm form, Model model) {
        Restaurant restaurant = restaurantService.findById(restaurantId);
        model.addAttribute("restaurant", restaurant);
        model.addAttribute("zones", tableService.findZones(restaurantId));
        model.addAttribute("zone", zone);

        LocalDate date = form.getBookingDate();
        LocalTime start = form.getStartTime();
        LocalTime end = form.getEndTime();
        Integer guests = form.getGuestsCount();

        if (date == null || start == null || end == null || guests == null) {
            return;   // ещё не выбрали дату и время — столики не показываем
        }
        if (!start.isBefore(end)) {
            model.addAttribute("error", "Время окончания должно быть позже времени начала");
            return;
        }
        if (guests < 1) {
            model.addAttribute("error", "Количество гостей должно быть больше нуля");
            return;
        }
        var tables = tableService.findAvailable(restaurantId, zone, date, start, end, guests);
        model.addAttribute("availableTables", tables);
        model.addAttribute("searched", true);
        if (tables.isEmpty()) {
            model.addAttribute("info", "На это время нет свободных мест. Попробуйте другое время или зону.");
        }
    }
}