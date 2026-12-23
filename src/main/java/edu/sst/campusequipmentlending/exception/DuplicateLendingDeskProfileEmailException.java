package edu.sst.campusequipmentlending.exception;

/** The contact email already belongs to another profile (409). */
public class DuplicateLendingDeskProfileEmailException extends RuntimeException {

    public DuplicateLendingDeskProfileEmailException() {
        super("A profile with this contact email already exists");
    }
}
