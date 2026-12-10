package com.example.restaurant.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Страница «Об авторе» */
@Slf4j
@Controller
public class AboutController {

    @GetMapping("/about")
    public String about() {
        log.debug("Открыта страница «Об авторе»");
        return "about";
    }
}