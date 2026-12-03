package com.lentd6190art.fpp.resource.exception;

/**
 * Thrown when a resource exists but cannot be booked.
 */
public class ResourceUnavailableException extends RuntimeException {

    public ResourceUnavailableException(String message) {
        super(message);
    }
}