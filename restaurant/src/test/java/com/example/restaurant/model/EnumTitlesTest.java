package com.example.restaurant.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EnumTitlesTest {

    @Test
    void everyEnumConstantHasRussianTitle() {
        for (BookingStatus s : BookingStatus.values()) {
            assertThat(s.getTitle()).isNotBlank();
        }
        for (Role r : Role.values()) {
            assertThat(r.getTitle()).isNotBlank();
        }
        for (Zone z : Zone.values()) {
            assertThat(z.getTitle()).isNotBlank();
        }
        assertThat(BookingStatus.NEW.getTitle()).isEqualTo("Новая");
        assertThat(Role.ADMIN.getTitle()).isEqualTo("Администратор");
        assertThat(Zone.PS5_ROOM.getTitle()).isEqualTo("Комната с PS5");
    }

    @Test
    void newEntitiesHaveDefaults() {
        assertThat(new Booking().getStatus()).isEqualTo(BookingStatus.NEW);
        assertThat(new Booking().getCreatedAt()).isNotNull();
        assertThat(new User().getRole()).isEqualTo(Role.GUEST);
        assertThat(new RestaurantTable().getActive()).isTrue();
        assertThat(new Review().getCreatedAt()).isNotNull();
    }
}
