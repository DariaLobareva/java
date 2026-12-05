package com.example.restaurant.controller;

import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import com.example.restaurant.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.Comparator;
import java.util.List;

/** Управление пользователями и ролями — только администратор */
@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/users")
public class AdminController {

    private final UserService userService;

    @GetMapping
    public String users(@RequestParam(required = false) String search,
                        @RequestParam(required = false) Role role,
                        Model model) {
        List<User> users = userService.findAll(search);
        if (role != null) {
            users = users.stream().filter(u -> u.getRole() == role).toList();
        }
        users = users.stream().sorted(Comparator.comparing(User::getFullName)).toList();

        model.addAttribute("users", users);
        model.addAttribute("roles", Role.values());
        model.addAttribute("search", search);
        model.addAttribute("role", role);
        return "admin-users";
    }

    @PostMapping("/{id}/role")
    public String changeRole(@PathVariable Long id, @RequestParam Role role,
                             Principal principal, RedirectAttributes redirect) {
        User user = userService.findById(id);
        if (user.getLogin().equals(principal.getName())) {
            log.warn("Администратор '{}' попытался изменить роль самому себе", principal.getName());
            redirect.addFlashAttribute("error", "Нельзя изменить роль самому себе");
            return "redirect:/admin/users";
        }
        userService.changeRole(id, role);
        redirect.addFlashAttribute("success", "Роль пользователя " + user.getFullName() + " изменена на «" + role.getTitle() + "»");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        User user = userService.findById(id);
        if (user.getLogin().equals(principal.getName())) {
            log.warn("Администратор '{}' попытался удалить самого себя", principal.getName());
            redirect.addFlashAttribute("error", "Нельзя удалить самого себя");
            return "redirect:/admin/users";
        }
        try {
            userService.delete(id);
            redirect.addFlashAttribute("success", "Пользователь удалён");
        } catch (DataIntegrityViolationException e) {
            log.warn("Не удалось удалить пользователя id={}: есть связанные данные", id);
            redirect.addFlashAttribute("error",
                    "Нельзя удалить пользователя, у которого есть бронирования или ресторан");
        }
        return "redirect:/admin/users";
    }
}