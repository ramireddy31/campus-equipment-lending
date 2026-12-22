package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body of PATCH /api/listings/{id}. Every field is optional: a missing field and an explicit null both mean "leave unchanged". */
public record EquipmentItemPatchRequest(
        @Pattern(regexp = EquipmentItemPatchRequest.NOT_BLANK, message = "must not be blank")
        @Size(max = 120)
        String assetName,

        @Pattern(regexp = EquipmentItemPatchRequest.NOT_BLANK, message = "must not be blank")
        @Size(max = 1000)
        String description,

        @Size(min = 1, message = "must not be empty")
        List<@NotBlank @Size(max = 50) String> equipmentCategories,

        Long ownerId
) {
    /** At least one non-space character. Skipped when the field is null. */
    static final String NOT_BLANK = "(?s).*\\S.*";
}
