package edu.sst.campusequipmentlending.dto;

import java.util.List;

public record LendingDeskProfileResponse(
        Long id,
        String name,
        String email,
        String equipmentSummary,
        List<String> supportedCategories
) {
}
