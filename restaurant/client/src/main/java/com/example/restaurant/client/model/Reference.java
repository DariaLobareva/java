package com.example.restaurant.client.model;

import java.util.List;

/** Справочники с сервера: зоны, роли и статусы броней */
public record Reference(List<Item> zones, List<Item> roles, List<Item> statuses) {
}
