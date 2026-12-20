package com.example.restaurant.controller;

import com.example.restaurant.dto.RegistrationForm;
import com.example.restaurant.exception.BookingException;
import com.example.restaurant.service.RestaurantService;
import com.example.restaurant.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// главная страница, вход и регистрация
@Slf4j
@Controller
@RequiredArgsConstructor
public class AuthController {
    private final UserService userService;
    private final RestaurantService restaurantService;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("restaurants", restaurantService.findAll(null, "name", "asc"));
        return "index";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/register")
    public String registerForm(Model model) {
        model.addAttribute("form", new RegistrationForm());
        return "register";
    }

    // аннотация @Valid проверяет поля формы, ошибки попадают в result
    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") RegistrationForm form,
                           BindingResult result,
                           RedirectAttributes redirect) {
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue("confirmPassword", "mismatch", "Пароли не совпадают");
        }
        if (result.hasErrors()) {
            log.debug("Форма регистрации содержит ошибки: {}", result.getErrorCount());
            return "register";
        }
        try {
            userService.register(form.getLogin(), form.getPassword(), form.getFullName(),
                    form.getPhone(), form.getEmail());
        } catch (BookingException e) {
            log.warn("Регистрация отклонена: {}", e.getMessage());
            result.reject("registration", e.getMessage());
            return "register";
        }
        redirect.addFlashAttribute("success", "Регистрация прошла успешно. Войдите в систему.");
        // после post делаем редирект, чтобы при обновлении страницы форма не отправилась ещё раз
        return "redirect:/login";
    }
}
