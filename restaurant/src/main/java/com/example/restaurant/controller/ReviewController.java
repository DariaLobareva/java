package com.example.restaurant.controller;

import com.example.restaurant.dto.ReviewForm;
import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.Booking;
import com.example.restaurant.service.BookingService;
import com.example.restaurant.service.ReviewService;
import com.example.restaurant.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/reviews")
public class ReviewController {

    private final ReviewService reviewService;
    private final BookingService bookingService;
    private final UserService userService;

    @GetMapping("/new")
    public String form(@RequestParam Long bookingId, Model model) {
        ReviewForm form = new ReviewForm();
        form.setBookingId(bookingId);
        model.addAttribute("form", form);
        model.addAttribute("booking", bookingService.findById(bookingId));
        return "review-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ReviewForm form,
                         BindingResult result,
                         Principal principal,
                         Model model,
                         RedirectAttributes redirect) {
        Booking booking = bookingService.findById(form.getBookingId());
        if (result.hasErrors()) {
            model.addAttribute("booking", booking);
            return "review-form";
        }
        try {
            reviewService.create(form.getBookingId(), userService.findByLogin(principal.getName()),
                    form.getRating(), form.getText());
        } catch (BookingException e) {
            log.warn("Отзыв к брони id={} не принят: {}", form.getBookingId(), e.getMessage());
            // после отката транзакции EntityManager очищается, и ранее загруженная бронь
            // становится отсоединённой (ленивые связи не загрузить) — читаем её заново
            model.addAttribute("booking", bookingService.findById(form.getBookingId()));
            model.addAttribute("error", e.getMessage());
            return "review-form";
        }
        redirect.addFlashAttribute("success", "Спасибо за отзыв!");
        return "redirect:/restaurants/" + booking.getTable().getRestaurant().getId();
    }
}