package dev.chargegrid;

import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import static dev.chargegrid.Booking.Status.*;

@Service
public class BookingService {
    static final List<Integer> POWER_KW = List.of(22, 22, 50, 50);
    static final int RATE = 12; // rupees per kWh
    private final BookingRepository bookings;

    public BookingService(BookingRepository bookings) {
        this.bookings = bookings;
    }

    public List<Booking> list() {
        return bookings.findAllByOrderByIdDesc();
    }

    // One local server handles reservations one at a time.
    public synchronized Booking reserve(int charger, String vehicle) {
        return bookings.save(prepare(charger, vehicle, list()));
    }

    static Booking prepare(int charger, String vehicle, List<Booking> currentBookings) {
        if (charger < 1 || charger > POWER_KW.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a charger.");
        }
        String plate = vehicle == null ? "" : vehicle.toUpperCase(Locale.ROOT).replaceAll("[ -]", "");
        if (!plate.matches("[A-Z0-9]{4,16}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use 4–16 letters or digits for the vehicle ID.");
        }
        for (Booking current : currentBookings) {
            if (current.status == COMPLETED || current.status == CANCELLED) continue;
            if (current.charger == charger) throw conflict("Charger already in use.");
            if (current.vehicle.equals(plate)) throw conflict("This vehicle already has an active booking.");
        }
        return new Booking(charger, plate, POWER_KW.get(charger - 1), RATE);
    }

    public synchronized Booking update(long id, String action) {
        Booking booking = bookings.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
        return bookings.save(apply(booking, action));
    }

    static Booking apply(Booking booking, String action) {
        switch (action) {
            case "start" -> {
                if (booking.status != RESERVED) throw conflict("Reserve the charger before starting.");
                booking.status = CHARGING;
            }
            case "cancel" -> {
                if (booking.status != RESERVED) throw conflict("Only a reservation can be cancelled.");
                booking.status = CANCELLED;
            }
            case "advance" -> {
                if (booking.status != CHARGING) throw conflict("Start charging first.");
                booking.minutes += 15;
            }
            case "stop" -> {
                if (booking.status != CHARGING) throw conflict("This session is not charging.");
                booking.status = COMPLETED;
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown action.");
        }
        return booking;
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }
}
