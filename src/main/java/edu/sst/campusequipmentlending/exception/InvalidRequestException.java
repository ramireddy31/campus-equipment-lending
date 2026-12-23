package edu.sst.campusequipmentlending.exception;

/** A service received data that breaks a rule (400). */
public class InvalidRequestException extends RuntimeException {

    public InvalidRequestException(String message) {
        super(message);
    }
}
