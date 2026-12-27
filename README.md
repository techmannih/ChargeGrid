# ChargeGrid

[Open the live demo](https://chargegrid-techmannih.vercel.app/)

A four-charger EV station simulator built with Java 21, Spring Boot, Spring Data JPA, H2, React and TypeScript. Reserve an available charger, start a session and print a simulated bill.

![ChargeGrid dashboard](preview.png)

## Public demo

The public demo runs the React interface and Spring Boot API together on Vercel. The Java service checks availability, validates session changes and calculates bills. Each browser keeps its own active sessions and latest 100 finished or cancelled bookings. Use fictional vehicle IDs. Choose **Reset demo** to restore the starter station.

## Run locally

Use JDK 21, Maven 3.9+, Node.js 22.12+ and npm. On macOS or Linux, open a terminal in this folder and run `./start.sh`. The first start downloads dependencies and builds the app. Open [ChargeGrid](http://127.0.0.1:8174). Stop with Ctrl+C.

## Try it

1. Select **Reserve** on charger 02 and enter a sample vehicle ID such as HR51AB1234.
2. Click **Start charging**, then **+15 min**. The simulator adds 15 minutes per click.
3. Click **Stop** to see the bill. At 22 kW, 15 minutes delivers 5.5 kWh. At ₹12 per kWh the total is ₹66.
4. Open **View bill** in the history to print the receipt again.
5. Reserve another port and try using the same vehicle on an available charger. The server rejects the duplicate. **Cancel** releases a reserved port.

The first launch creates three sample bookings. History persists in the local H2 database under `data/`. This is a single-user demo with fictional data, fixed power and a flat tariff. It does not connect to charging equipment or process payments.

## Code guide

Open `src/main/java/dev/chargegrid`.

- `Booking.java` stores one booking and calculates energy and charges. A booking moves from reserved to charging to completed. A pending reservation can also be cancelled.
- `BookingRepository.java` reads and saves bookings using Spring Data JPA.
- `BookingService.java` checks availability and allowed actions. A synchronized method handles one change at a time within a single server process.
- `BookingController.java` exposes the JSON API. The React UI is in `web/src/main.tsx`.

## API and tests

- `GET /api/bookings` returns charger ratings, the tariff and bookings.
- `POST /api/bookings` accepts a charger number and a vehicle ID.
- `POST /api/bookings/{id}/{action}` accepts start, advance, stop or cancel. Send an empty JSON object with the JSON content type.

Run `mvn test` with JDK 21 for the seven JUnit tests. They use a separate in-memory database. For live UI edits, keep the backend running and run `cd web && npm run dev` in a second terminal. Open [Vite](http://127.0.0.1:5174).

## Example walkthrough

Explain why an active booking must be unique for both the port and vehicle. Demonstrate a rejected booking, release the port, then show how time and power determine the final bill.
