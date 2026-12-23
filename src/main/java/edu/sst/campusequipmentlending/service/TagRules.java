package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Tag handling shared by both services. */
final class TagRules {

    private static final int MAX_LENGTH = 40;

    private TagRules() {
    }

    /** Keeps the first spelling when two differ only by letter case. */
    static Set<String> clean(List<String> tags) {
        Map<String, String> byLowerCase = new LinkedHashMap<>();
        for (String tag : tags) {
            byLowerCase.putIfAbsent(tag.toLowerCase(Locale.ROOT), tag);
        }
        return new LinkedHashSet<>(byLowerCase.values());
    }

    /** Alphabetical order, so responses are the same every time (a stored set has no order). */
    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    static String requireSearchTag(String tag) {
        String trimmed = tag == null ? "" : tag.strip();
        if (trimmed.isEmpty() || trimmed.length() > MAX_LENGTH) {
            throw new InvalidRequestException("tag must have 1 to " + MAX_LENGTH + " characters");
        }
        return trimmed;
    }
}
