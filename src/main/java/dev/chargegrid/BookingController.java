package dev.chargegrid;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    record Request(int charger, String vehicle) { }
    record Station(List<Integer> powerKw, int rate, List<Booking> bookings) { }

    @GetMapping
    Station station() {
        return new Station(BookingService.POWER_KW, BookingService.RATE, service.list());
    }

    @PostMapping
    Booking reserve(@RequestBody Request request) {
        return service.reserve(request.charger(), request.vehicle());
    }

    @PostMapping(value = "/{id}/{action}", consumes = "application/json")
    Booking change(@PathVariable long id, @PathVariable String action) {
        return service.update(id, action);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> error(ResponseStatusException problem) {
        return ResponseEntity.status(problem.getStatusCode()).body(Map.of("error", problem.getReason()));
    }
}
