package com.example.restaurant.controller.api;

import com.example.restaurant.configuration.OpenApiConfig;
import com.example.restaurant.dto.api.ApiError;
import com.example.restaurant.dto.api.ReviewRequest;
import com.example.restaurant.dto.api.ReviewResponse;
import com.example.restaurant.service.ReviewService;
import com.example.restaurant.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

// api отзывов
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/reviews")
@SecurityRequirement(name = OpenApiConfig.SECURITY_SCHEME)
@Tag(name = "Отзывы", description = "Отзыв гостя о завершённом визите")
public class ReviewApiController {
    private final ReviewService reviewService;
    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оставить отзыв",
            description = "Только о своей брони в статусе COMPLETED и только один раз.")
    @ApiResponse(responseCode = "201", description = "Отзыв сохранён")
    @ApiResponse(responseCode = "400", description = "Бронь чужая, визит не завершён или отзыв уже есть",
            content = @Content(schema = @Schema(implementation = ApiError.class)))
    public ReviewResponse create(@Valid @RequestBody ReviewRequest request, Principal principal) {
        return ReviewResponse.from(reviewService.create(request.bookingId(),
                userService.findByLogin(principal.getName()), request.rating(), request.text()));
    }
}
