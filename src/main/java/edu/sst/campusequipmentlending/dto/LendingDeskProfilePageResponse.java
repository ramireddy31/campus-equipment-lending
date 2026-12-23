package edu.sst.campusequipmentlending.dto;

import java.util.List;

/** One page of results. "page" starts at 0, and the totals cover every page. */
public record LendingDeskProfilePageResponse(
        List<LendingDeskProfileResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
