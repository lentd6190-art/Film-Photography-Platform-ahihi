
package com.lentd6190art.fpp.booking.exception;

/**
 * Thrown when a requested resource does not exist
 * in the Resource Service.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
