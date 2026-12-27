package dev.chargegrid;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "demo.seed", havingValue = "true", matchIfMissing = true)
public class SampleData implements CommandLineRunner {
    private final BookingService service;

    public SampleData(BookingService service) {
        this.service = service;
    }

    public void run(String... args) {
        if (!service.list().isEmpty()) return;
        Booking past = service.reserve(4, "HR51DE2178");
        service.update(past.id, "start");
        service.update(past.id, "advance");
        service.update(past.id, "stop");

        Booking active = service.reserve(1, "DL3CEV8062");
        service.update(active.id, "start");
        service.update(active.id, "advance");
        service.update(active.id, "advance");
        service.reserve(3, "HR26QC4180");
    }
}
