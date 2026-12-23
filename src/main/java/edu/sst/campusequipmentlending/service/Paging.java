package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Paging rules shared by both services. */
final class Paging {

    static final int MAX_SIZE = 100;

    private Paging() {
    }

    /** Always sorted by ID, so a record cannot appear on two pages. */
    static Pageable byId(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("page must not be negative");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidRequestException("size must be between 1 and " + MAX_SIZE);
        }
        // The database offset is an int. A larger page is empty anyway, so read the last possible one.
        int lastReadablePage = Integer.MAX_VALUE / size;
        return PageRequest.of(Math.min(page, lastReadablePage), size, Sort.by("id"));
    }

    static boolean isFirst(int page, Page<?> result) {
        return page == 0 || result.getTotalElements() == 0;
    }

    /** Also true for a page after the last one, and when nothing matched. */
    static boolean isLast(int page, Page<?> result) {
        return page >= result.getTotalPages() - 1;
    }
}
