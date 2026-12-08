package com.example.restaurant.client.model;

/** Столик ресторана */
public record TableInfo(Long id, Integer number, Integer seats, String zone, String zoneTitle, Boolean active) {

    @Override
    public String toString() {
        return "Столик №" + number + " — " + seats + " мест, " + zoneTitle;
    }
}
