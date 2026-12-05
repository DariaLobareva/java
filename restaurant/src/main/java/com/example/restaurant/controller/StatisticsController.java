package com.example.restaurant.controller;

import com.example.restaurant.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Статистика — только администратор */
@Slf4j
@Controller
@RequiredArgsConstructor
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/statistics")
    public String statistics(Model model) {
        log.debug("Открыта страница статистики");
        model.addAttribute("totalUsers", statisticsService.totalUsers());
        model.addAttribute("totalBookings", statisticsService.totalBookings());
        model.addAttribute("averageWait", statisticsService.averageWaitMinutes());
        model.addAttribute("byStatus", statisticsService.bookingsByStatus());
        model.addAttribute("byRestaurant", statisticsService.bookingsByRestaurant());
        model.addAttribute("byHour", statisticsService.bookingsByHour());
        model.addAttribute("ratings", statisticsService.ratingByRestaurant());
        return "statistics";
    }
}