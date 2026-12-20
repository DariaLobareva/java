package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.RoleRequest;
import com.example.restaurant.dto.api.UserResponse;
import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.ConflictException;
import com.example.restaurant.model.Role;
import com.example.restaurant.model.User;
import com.example.restaurant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

// api для админа: пользователи и роли
@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/users")
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Администрирование: пользователи", description = "Список пользователей, смена ролей, удаление")
@ApiResponse(responseCode = "403", description = "Нужна роль ADMIN",
        content = @Content(schema = @Schema(implementation = ApiError.class)))
public class AdminUserApiController {
    private final UserService userService;

    @GetMapping
    @Operation(summary = "Пользователи", description = "Поиск по ФИО и фильтр по роли, сортировка по ФИО.")
    public List<UserResponse> list(@Parameter(description = "Часть ФИО") @RequestParam(required = false) String search,
                                   @Parameter(description = "Роль") @RequestParam(required = false) Role role) {
        return userService.search(search, role).stream().map(UserResponse::from).toList();
    }

    @PutMapping("/{id}/role")
    @Operation(summary = "Изменить роль", description = "Администратор не может изменить роль самому себе.")
    @ApiResponse(responseCode = "200", description = "Роль изменена")
    @ApiResponse(responseCode = "400", description = "Попытка изменить свою роль",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public UserResponse changeRole(@PathVariable Long id, @Valid @RequestBody RoleRequest request,
                                   Principal principal) {
        User user = userService.findById(id);
        if (user.getLogin().equals(principal.getName())) {
            log.warn("Администратор '{}' попытался изменить роль самому себе", principal.getName());
            throw new BookingException("Нельзя изменить роль самому себе");
        }
        userService.changeRole(id, request.role());
        return UserResponse.from(userService.findById(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить пользователя", description = "Нельзя удалить себя и пользователя с бронями.")
    @ApiResponse(responseCode = "204", description = "Пользователь удалён")
    @ApiResponse(responseCode = "409", description = "У пользователя есть бронирования",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public void delete(@PathVariable Long id, Principal principal) {
        User user = userService.findById(id);
        if (user.getLogin().equals(principal.getName())) {
            log.warn("Администратор '{}' попытался удалить самого себя", principal.getName());
            throw new BookingException("Нельзя удалить самого себя");
        }
        try {
            userService.delete(id);
        } catch (DataIntegrityViolationException e) {
            log.warn("Не удалось удалить пользователя id={}: есть связанные данные", id);
            throw new ConflictException("Нельзя удалить пользователя, у которого есть бронирования");
        }
    }
}
