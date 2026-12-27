package dev.chargegrid;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class Booking {
    enum Status { RESERVED, CHARGING, COMPLETED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public int charger;
    public String vehicle;
    public int powerKw;
    public int minutes;
    public int rate;
    public LocalDateTime created = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    public Status status = Status.RESERVED;

    protected Booking() { }

    Booking(int charger, String vehicle, int powerKw, int rate) {
        this.charger = charger;
        this.vehicle = vehicle;
        this.powerKw = powerKw;
        this.rate = rate;
    }

    // The simulator assumes constant power for the full session.
    public double getEnergyKwh() {
        return powerKw * minutes / 60.0;
    }

    public long getBillPaise() {
        return Math.round(getEnergyKwh() * rate * 100);
    }
}
