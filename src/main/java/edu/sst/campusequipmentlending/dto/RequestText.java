package edu.sst.campusequipmentlending.dto;

import java.util.List;

/** Trims request text while the DTO is built, so the length rules apply to the trimmed value. */
final class RequestText {

    private RequestText() {
    }

    static String trim(String text) {
        return text == null ? null : text.strip();
    }

    /** Null tags are kept, so validation can report them. */
    static List<String> trimAll(List<String> tags) {
        return tags == null ? null : tags.stream().map(RequestText::trim).toList();
    }
}
