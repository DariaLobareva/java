package com.example.restaurant.controller;

import com.example.restaurant.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

/** Личные данные пользователя */
@Slf4j
@Controller
@RequiredArgsConstructor
public class ProfileController {

    private final UserService userService;

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        model.addAttribute("user", userService.findByLogin(principal.getName()));
        return "profile";
    }

    @PostMapping("/profile")
    public String update(@RequestParam String fullName,
                         @RequestParam(required = false) String phone,
                         @RequestParam(required = false) String email,
                         Principal principal,
                         RedirectAttributes redirect) {
        if (fullName.isBlank()) {
            log.warn("Пользователь '{}' отправил пустое ФИО", principal.getName());
            redirect.addFlashAttribute("error", "ФИО не может быть пустым");
            return "redirect:/profile";
        }
        userService.updateProfile(principal.getName(), fullName.trim(), phone, email);
        redirect.addFlashAttribute("success", "Данные сохранены");
        return "redirect:/profile";
    }
}