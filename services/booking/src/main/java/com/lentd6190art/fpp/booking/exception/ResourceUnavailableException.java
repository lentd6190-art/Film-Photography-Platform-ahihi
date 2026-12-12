
package com.lentd6190art.fpp.booking.exception;

/**
 * Thrown when a resource exists but cannot currently
 * be used for a reservation.
 */
public class ResourceUnavailableException extends RuntimeException {

    public ResourceUnavailableException(String message) {
        super(message);
    }
}
