package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.RestaurantTable;
import com.example.restaurant.model.Zone;
import com.example.restaurant.repository.BookingRepository;
import com.example.restaurant.repository.RestaurantTableRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TableService {

    private final RestaurantTableRepository tableRepository;
    private final BookingRepository bookingRepository;

    public List<RestaurantTable> findByRestaurant(Long restaurantId) {
        return tableRepository.findByRestaurantIdOrderByNumber(restaurantId);
    }

    public RestaurantTable findById(Long id) {
        return tableRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Столик с id " + id + " не найден"));
    }

    /** Зоны, которые есть в ресторане (например, 1 этаж и 2 этаж) */
    public List<Zone> findZones(Long restaurantId) {
        return tableRepository.findZonesByRestaurantId(restaurantId).stream().sorted().toList();
    }

    /**
     * Свободные столики на выбранные дату и время для нужного числа гостей.
     * Если зона не выбрана (zone == null), ищем во всех зонах.
     */
    public List<RestaurantTable> findAvailable(Long restaurantId, Zone zone, LocalDate date,
                                               LocalTime start, LocalTime end, int guests) {
        if (!start.isBefore(end)) {
            throw new BookingException("Время окончания должно быть позже времени начала");
        }
        if (guests < 1) {
            throw new BookingException("Количество гостей должно быть больше нуля");
        }
        List<RestaurantTable> tables = (zone == null)
                ? tableRepository.findByRestaurantIdAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
                restaurantId, guests)
                : tableRepository.findByRestaurantIdAndZoneAndActiveTrueAndSeatsGreaterThanEqualOrderByNumber(
                restaurantId, zone, guests);

        return tables.stream()
                .filter(t -> !bookingRepository.existsOverlap(t.getId(), date, start, end))
                .toList();
    }

    @Transactional
    public RestaurantTable save(RestaurantTable table) {
        if (table.getSeats() == null || table.getSeats() < 1) {
            throw new BookingException("Количество мест должно быть больше нуля");
        }
        if (table.getZone() == null) {
            throw new BookingException("Выберите зону");
        }
        boolean isNew = table.getId() == null;
        Long restaurantId = table.getRestaurant().getId();
        // номер столика уникален в пределах ресторана — и при создании, и при редактировании
        boolean duplicate = isNew
                ? tableRepository.existsByRestaurantIdAndNumber(restaurantId, table.getNumber())
                : tableRepository.existsByRestaurantIdAndNumberAndIdNot(restaurantId, table.getNumber(), table.getId());
        if (duplicate) {
            throw new BookingException("Столик №" + table.getNumber() + " уже есть в этом ресторане");
        }
        RestaurantTable saved = tableRepository.save(table);
        log.info("Столик id={} (№{}, мест {}, зона {}, активен {}) ресторана id={} {}", saved.getId(),
                saved.getNumber(), saved.getSeats(), saved.getZone(), saved.getActive(), restaurantId,
                isNew ? "создан" : "изменён");
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        RestaurantTable table = findById(id);
        tableRepository.delete(table);
        tableRepository.flush();
        log.info("Столик id={} (№{}) удалён", id, table.getNumber());
    }
}