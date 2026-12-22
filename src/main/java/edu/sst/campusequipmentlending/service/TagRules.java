package edu.sst.campusequipmentlending.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Tag handling shared by both services. */
final class TagRules {

    private TagRules() {
    }

    /** Trims tags and keeps the first spelling when two differ only by letter case. */
    static Set<String> clean(List<String> tags) {
        Map<String, String> byLowerCase = new LinkedHashMap<>();
        for (String tag : tags) {
            String trimmed = tag.trim();
            byLowerCase.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
        }
        return new LinkedHashSet<>(byLowerCase.values());
    }

    /** Alphabetical order, so responses are the same every time (a stored set has no order). */
    static List<String> sorted(Collection<String> tags) {
        return tags.stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    static String requireSearchTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tag.trim();
    }
}
