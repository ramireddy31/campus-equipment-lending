package edu.sst.campusequipmentlending.exception;

/** The requested equipment item does not exist (404). */
public class EquipmentItemNotFoundException extends RuntimeException {

    public EquipmentItemNotFoundException(Long id) {
        super("Equipment item " + id + " was not found");
    }
}
