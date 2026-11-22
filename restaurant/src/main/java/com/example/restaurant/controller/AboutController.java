package com.example.restaurant.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Страница «Об авторе» */
@Controller
public class AboutController {

    @GetMapping("/about")
    public String about() {
        return "about";
    }
}