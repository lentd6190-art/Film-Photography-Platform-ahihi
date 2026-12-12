package com.lentd6190art.fpp.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the Booking Microservice.
 *
 * Spring Boot uses this class to:
 * - Start the embedded web server.
 * - Configure application components.
 * - Scan components under the booking package.
 * - Initialize auto-configured Spring beans.
 */
@SpringBootApplication(excludeName = "org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration")
public class BookingServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookingServiceApplication.class, args);
    }
}
