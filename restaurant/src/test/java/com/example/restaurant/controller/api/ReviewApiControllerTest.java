package com.example.restaurant.controller.api;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.model.BookingStatus;
import com.example.restaurant.service.ReviewService;
import com.example.restaurant.service.UserService;
import com.example.restaurant.support.MvcTestConfig;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReviewApiController.class)
@Import(MvcTestConfig.class)
@WithMockUser(username = "guest")
class ReviewApiControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private ReviewService reviewService;
    @MockitoBean
    private UserService userService;

    @Test
    void createReview() throws Exception {
        when(userService.findByLogin("guest")).thenReturn(TestData.guest());
        var review = TestData.review(7L, TestData.booking(BookingStatus.COMPLETED), 5);
        when(reviewService.create(eq(100L), any(), eq(5), eq("Супер"))).thenReturn(review);

        mvc.perform(post("/api/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":100,\"rating\":5,\"text\":\"Супер\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.rating").value(5));
    }

    @Test
    void reviewErrors() throws Exception {
        mvc.perform(post("/api/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":100,\"rating\":9}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.rating").value("Оценка от 1 до 5"));

        when(reviewService.create(any(), any(), anyInt(), any()))
                .thenThrow(new BookingException("Вы уже оставили отзыв об этом визите"));
        mvc.perform(post("/api/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":100,\"rating\":4}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Вы уже оставили отзыв об этом визите"));
    }
}
