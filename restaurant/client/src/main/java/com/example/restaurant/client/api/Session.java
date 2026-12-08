package com.example.restaurant.client.api;

import com.example.restaurant.client.model.Reference;
import com.example.restaurant.client.model.User;

/** Текущий сеанс работы: подключение к серверу, вошедший пользователь и справочники */
public final class Session {

    private static RestaurantApi api;
    private static User user;
    private static Reference reference;

    private Session() {
    }

    public static void start(RestaurantApi api, User user, Reference reference) {
        Session.api = api;
        Session.user = user;
        Session.reference = reference;
    }

    public static void end() {
        if (api != null) {
            api.logout();
        }
        user = null;
        reference = null;
    }

    public static RestaurantApi api() {
        return api;
    }

    public static User user() {
        return user;
    }

    public static void updateUser(User updated) {
        user = updated;
    }

    public static Reference reference() {
        return reference;
    }

    public static boolean isAdmin() {
        return user != null && user.isAdmin();
    }
}
