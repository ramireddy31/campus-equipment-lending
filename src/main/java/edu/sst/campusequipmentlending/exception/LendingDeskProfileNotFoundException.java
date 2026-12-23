package edu.sst.campusequipmentlending.exception;

/** The requested profile, or the owner of a listing, does not exist (404). */
public class LendingDeskProfileNotFoundException extends RuntimeException {

    public LendingDeskProfileNotFoundException(Long id) {
        super("Lending desk profile " + id + " was not found");
    }
}
