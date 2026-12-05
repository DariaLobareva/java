package com.example.restaurant.service;

import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.Restaurant;
import com.example.restaurant.repository.RestaurantRepository;
import com.example.restaurant.repository.ReviewRepository;
import com.example.restaurant.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RestaurantServiceTest {

    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @InjectMocks
    private RestaurantService restaurantService;

    private final Restaurant rome = TestData.restaurant(1L, "Мама в Риме");
    private final Restaurant milan = TestData.restaurant(2L, "Папа в Милане");

    @Test
    void findAllWithoutSearchUsesSortWithDefaults() {
        when(restaurantRepository.findAll(any(Sort.class))).thenReturn(List.of(rome));

        assertThat(restaurantService.findAll(null, null, null)).containsExactly(rome);
        verify(restaurantRepository).findAll(Sort.by(Sort.Direction.ASC, "name"));

        restaurantService.findAll("  ", " ", "DESC");
        verify(restaurantRepository).findAll(Sort.by(Sort.Direction.DESC, "name"));

        restaurantService.findAll(null, "city", "asc");
        verify(restaurantRepository).findAll(Sort.by(Sort.Direction.ASC, "city"));
    }

    @Test
    void findAllWithSearch() {
        when(restaurantRepository.findByNameContainingIgnoreCaseOrCityContainingIgnoreCaseOrThemeContainingIgnoreCase(
                "рим", "рим", "рим", Sort.by(Sort.Direction.ASC, "name"))).thenReturn(List.of(rome));
        assertThat(restaurantService.findAll("рим", "name", "asc")).containsExactly(rome);
    }

    @Test
    void searchByRatingAscAndDesc() {
        when(restaurantRepository.findAll(any(Sort.class))).thenReturn(List.of(rome, milan));
        when(reviewRepository.averageRating(1L)).thenReturn(4.0);
        when(reviewRepository.averageRating(2L)).thenReturn(4.66);

        RestaurantService.SearchResult asc = restaurantService.search(null, "rating", "asc");
        assertThat(asc.restaurants()).containsExactly(rome, milan);
        assertThat(asc.ratings()).containsEntry(1L, 4.0).containsEntry(2L, 4.7);
        assertThat(asc.sort()).isEqualTo("rating");

        assertThat(restaurantService.search(null, "rating", "desc").restaurants()).containsExactly(milan, rome);
    }

    @Test
    void searchWithUnknownSortFallsBackToName() {
        when(restaurantRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))).thenReturn(List.of(rome));
        RestaurantService.SearchResult result = restaurantService.search(null, "password", "asc");
        assertThat(result.sort()).isEqualTo("name");
        assertThat(result.ratings()).containsEntry(1L, 0.0);

        when(restaurantRepository.findAll(Sort.by(Sort.Direction.ASC, "city"))).thenReturn(List.of(rome));
        assertThat(restaurantService.search(null, "city", "asc").sort()).isEqualTo("city");
    }

    @Test
    void findById() {
        when(restaurantRepository.findById(1L)).thenReturn(Optional.of(rome));
        when(restaurantRepository.findById(9L)).thenReturn(Optional.empty());
        assertThat(restaurantService.findById(1L)).isSameAs(rome);
        assertThatThrownBy(() -> restaurantService.findById(9L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void saveChecksWorkingHours() {
        rome.setOpenTime(LocalTime.of(23, 0));
        rome.setCloseTime(LocalTime.of(10, 0));
        assertThatThrownBy(() -> restaurantService.save(rome)).isInstanceOf(IllegalArgumentException.class);
        rome.setCloseTime(LocalTime.of(23, 0));
        assertThatThrownBy(() -> restaurantService.save(rome)).isInstanceOf(IllegalArgumentException.class);
        verify(restaurantRepository, never()).save(any());
    }

    @Test
    void saveCreatesAndUpdates() {
        Restaurant fresh = TestData.restaurant(null, "Новый");
        fresh.setOpenTime(null);
        when(restaurantRepository.save(fresh)).thenAnswer(inv -> {
            fresh.setId(5L);
            return fresh;
        });
        assertThat(restaurantService.save(fresh).getId()).isEqualTo(5L);

        rome.setCloseTime(null);
        when(restaurantRepository.save(rome)).thenReturn(rome);
        assertThat(restaurantService.save(rome)).isSameAs(rome);

        rome.setCloseTime(LocalTime.of(23, 0));
        assertThat(restaurantService.save(rome)).isSameAs(rome);
    }

    @Test
    void deleteRemovesAndFlushes() {
        when(restaurantRepository.findById(1L)).thenReturn(Optional.of(rome));
        restaurantService.delete(1L);
        verify(restaurantRepository).delete(rome);
        verify(restaurantRepository).flush();
    }

    @Test
    void averageRatingRoundsAndDefaultsToZero() {
        when(reviewRepository.averageRating(1L)).thenReturn(null);
        when(reviewRepository.averageRating(2L)).thenReturn(3.333);
        assertThat(restaurantService.averageRating(1L)).isZero();
        assertThat(restaurantService.averageRating(2L)).isEqualTo(3.3);
    }
}
