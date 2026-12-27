package dev.chargegrid;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:test", "demo.seed=false"})
class BookingTest {
    @Autowired BookingService service;
    @Autowired BookingRepository repository;

    @BeforeEach void cleanDatabase() {
        repository.deleteAll();
    }

    @Test void chargeAndBill() {
        long id = service.reserve(1, "HR 51 BC 1234").id;
        service.update(id, "start");
        service.update(id, "advance");
        Booking bill = service.update(id, "stop");
        assertEquals(15, bill.minutes);
        assertEquals(5.5, bill.getEnergyKwh());
        assertEquals(6600, bill.getBillPaise());
        assertEquals(Booking.Status.COMPLETED, bill.status);
        assertNotNull(service.reserve(1, "NEXT1"));
    }

    @Test void cannotDoubleBookCharger() {
        service.reserve(1, "CAR1");
        var error = assertThrows(ResponseStatusException.class, () -> service.reserve(1, "CAR2"));
        assertEquals(409, error.getStatusCode().value());
    }

    @Test void vehicleIdsIgnoreSpacingAndCase() {
        service.reserve(1, "car 123");
        assertThrows(ResponseStatusException.class, () -> service.reserve(2, "CAR-123"));
    }

    @Test void cancelReleasesCharger() {
        long id = service.reserve(2, "CAR2").id;
        service.update(id, "cancel");
        assertThrows(ResponseStatusException.class, () -> service.update(id, "start"));
        assertNotNull(service.reserve(2, "CAR2"));
    }

    @Test void cannotBillBeforeStartingOrChangeFinishedBill() {
        long id = service.reserve(3, "CAR3").id;
        assertThrows(ResponseStatusException.class, () -> service.update(id, "stop"));
        service.update(id, "start");
        service.update(id, "advance");
        assertEquals(15000, service.update(id, "stop").getBillPaise());
        assertThrows(ResponseStatusException.class, () -> service.update(id, "advance"));
    }

    @Test void publicDemoKeepsReservationsOutOfSharedHistory() {
        BookingController controller = new BookingController(service);
        controller.demo = true;
        var command = new BookingController.Request(2, "CAR7", new java.util.ArrayList<>());
        var car = controller.reserve(command);
        car.id = 7L;
        command.active().add(car);
        assertThrows(ResponseStatusException.class, () -> controller.reserve(command));
        controller.change(7, "start", command);
        controller.change(7, "advance", command);
        assertEquals(6600, controller.change(7, "stop", command).getBillPaise());
        assertTrue(controller.station().bookings().isEmpty());
    }

    @Test void rejectBadInput() {
        assertThrows(ResponseStatusException.class, () -> service.reserve(5, "CAR4"));
        assertThrows(ResponseStatusException.class, () -> service.reserve(1, "   "));
    }
}
