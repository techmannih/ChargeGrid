package dev.chargegrid;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @Value("${demo.public:false}") boolean demo;

    record Request(int charger, String vehicle, List<Booking> active) {
        List<Booking> activeBookings() {
            if (active == null || active.size() > 4 || active.contains(null)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid charger list.");
            }
            return active;
        }
    }
    record Station(List<Integer> powerKw, int rate, List<Booking> bookings, boolean demo) { }

    @GetMapping
    Station station() {
        return new Station(BookingService.POWER_KW, BookingService.RATE, service.list(), demo);
    }

    @PostMapping
    Booking reserve(@RequestBody Request request) {
        if (demo) return BookingService.prepare(request.charger(), request.vehicle(), request.activeBookings());
        return service.reserve(request.charger(), request.vehicle());
    }

    @PostMapping(value = "/{id}/{action}", consumes = "application/json")
    Booking change(@PathVariable long id, @PathVariable String action,
                   @RequestBody(required = false) Request request) {
        // In public mode, only the visitor's active bookings go through the rules.
        // No public request changes the server's sample rows.
        if (demo) {
            if (request == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Missing session.");
            Booking current = request.activeBookings().stream()
                .filter(b -> b.id != null && b.id == id).findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found."));
            if (current.charger < 1 || current.charger > 4 || current.minutes < 0 || current.minutes > 100000) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid booking.");
            }
            current.rate = BookingService.RATE;
            current.powerKw = BookingService.POWER_KW.get(current.charger - 1);
            return BookingService.apply(current, action);
        }
        return service.update(id, action);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> error(ResponseStatusException problem) {
        return ResponseEntity.status(problem.getStatusCode()).body(Map.of("error", problem.getReason()));
    }
}
