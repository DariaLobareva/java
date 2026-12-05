package com.example.restaurant.service;

import com.example.restaurant.exception.BookingException;
import com.example.restaurant.exception.NotFoundException;
import com.example.restaurant.model.*;
import com.example.restaurant.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final TableService tableService;

    @Transactional
    public Booking create(User user, Long tableId, LocalDate date, LocalTime start,
                          LocalTime end, int guests, String comment) {
        RestaurantTable table = tableService.findById(tableId);
        Restaurant restaurant = table.getRestaurant();

        // 1. Дата и время не в прошлом
        if (date == null || start == null || end == null) {
            throw new BookingException("Укажите дату и время бронирования");
        }
        if (LocalDateTime.of(date, start).isBefore(LocalDateTime.now())) {
            throw new BookingException("Нельзя забронировать столик на прошедшее время");
        }
        // 2. Время окончания позже начала
        if (!start.isBefore(end)) {
            throw new BookingException("Время окончания должно быть позже времени начала");
        }
        // 3. В часы работы ресторана
        if (restaurant.getOpenTime() != null && restaurant.getCloseTime() != null
                && (start.isBefore(restaurant.getOpenTime()) || end.isAfter(restaurant.getCloseTime()))) {
            throw new BookingException("Ресторан работает с " + restaurant.getOpenTime()
                    + " до " + restaurant.getCloseTime());
        }
        // 4. Столик доступен и вмещает гостей
        if (!table.getActive()) {
            throw new BookingException("Этот столик сейчас недоступен для бронирования");
        }
        if (guests < 1) {
            throw new BookingException("Количество гостей должно быть больше нуля");
        }
        if (guests > table.getSeats()) {
            throw new BookingException("За столиком только " + table.getSeats() + " мест");
        }
        // 5. Столик не занят на это время
        if (bookingRepository.existsOverlap(tableId, date, start, end)) {
            throw new BookingException("Столик уже занят на это время, выберите другое");
        }

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setTable(table);
        booking.setBookingDate(date);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setGuestsCount(guests);
        booking.setComment(comment);
        booking.setStatus(BookingStatus.NEW);
        Booking saved = bookingRepository.save(booking);
        log.info("Создана бронь id={} пользователем '{}': ресторан id={}, столик №{}, {} {}-{}, гостей {}",
                saved.getId(), user.getLogin(), restaurant.getId(), table.getNumber(), date, start, end, guests);
        return saved;
    }

    public Booking findById(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Бронирование с id " + id + " не найдено"));
    }

    public List<Booking> findByUser(Long userId) {
        return bookingRepository.findByUserIdOrderByBookingDateDescStartTimeDesc(userId);
    }

    public List<Booking> findByRestaurant(Long restaurantId) {
        return bookingRepository.findByTableRestaurantIdOrderByBookingDateDescStartTimeDesc(restaurantId);
    }

    public List<Booking> findAll() {
        return bookingRepository.findAll();
    }

    /** Брони пользователя, при необходимости только в указанном статусе */
    public List<Booking> findByUser(Long userId, BookingStatus status) {
        List<Booking> bookings = findByUser(userId);
        if (status == null) {
            return bookings;
        }
        return bookings.stream().filter(b -> b.getStatus() == status).toList();
    }

    /**
     * Поиск броней для администратора: фильтры по ресторану, статусу, дате, гостю
     * (ФИО или логин) и сортировка: date (по умолчанию), guests, created, guest, restaurant.
     */
    public List<Booking> search(Long restaurantId, BookingStatus status, LocalDate date,
                                String guest, String sort, String dir) {
        List<Booking> bookings = (restaurantId == null) ? findAll() : findByRestaurant(restaurantId);

        if (status != null) {
            bookings = bookings.stream().filter(b -> b.getStatus() == status).toList();
        }
        if (date != null) {
            bookings = bookings.stream().filter(b -> b.getBookingDate().equals(date)).toList();
        }
        if (guest != null && !guest.isBlank()) {
            String q = guest.toLowerCase();
            bookings = bookings.stream()
                    .filter(b -> b.getUser().getFullName().toLowerCase().contains(q)
                            || b.getUser().getLogin().toLowerCase().contains(q))
                    .toList();
        }

        Comparator<Booking> comparator = switch (sort == null ? "date" : sort) {
            case "guests" -> Comparator.comparing(Booking::getGuestsCount);
            case "created" -> Comparator.comparing(Booking::getCreatedAt);
            case "guest" -> Comparator.comparing(b -> b.getUser().getFullName());
            case "restaurant" -> Comparator.comparing(b -> b.getTable().getRestaurant().getName());
            default -> Comparator.comparing(Booking::getBookingDate).thenComparing(Booking::getStartTime);
        };
        if ("desc".equalsIgnoreCase(dir)) {
            comparator = comparator.reversed();
        }
        return bookings.stream().sorted(comparator).toList();
    }

    @Transactional
    public void confirm(Long bookingId) {
        Booking booking = findById(bookingId);
        checkStatus(booking, BookingStatus.NEW);
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setProcessedAt(LocalDateTime.now());
        log.info("Бронь id={} подтверждена", bookingId);
    }

    @Transactional
    public void reject(Long bookingId, String reason) {
        Booking booking = findById(bookingId);
        checkStatus(booking, BookingStatus.NEW);
        if (reason == null || reason.isBlank()) {
            throw new BookingException("Укажите причину отказа");
        }
        booking.setStatus(BookingStatus.REJECTED);
        booking.setRejectReason(reason);
        booking.setProcessedAt(LocalDateTime.now());
        log.info("Бронь id={} отклонена, причина: {}", bookingId, reason);
    }

    @Transactional
    public void complete(Long bookingId) {
        Booking booking = findById(bookingId);
        checkStatus(booking, BookingStatus.CONFIRMED);
        booking.setStatus(BookingStatus.COMPLETED);
        log.info("Бронь id={} завершена (визит состоялся)", bookingId);
    }

    @Transactional
    public void cancel(Long bookingId, User user) {
        Booking booking = findById(bookingId);
        if (!booking.getUser().getId().equals(user.getId())) {
            throw new BookingException("Можно отменить только своё бронирование");
        }
        if (booking.getStatus() != BookingStatus.NEW && booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BookingException("Это бронирование уже нельзя отменить");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        log.info("Бронь id={} отменена пользователем '{}'", bookingId, user.getLogin());
    }

    private void checkStatus(Booking booking, BookingStatus expected) {
        if (booking.getStatus() != expected) {
            throw new BookingException("Действие недоступно: бронирование в статусе " + booking.getStatus());
        }
    }
}