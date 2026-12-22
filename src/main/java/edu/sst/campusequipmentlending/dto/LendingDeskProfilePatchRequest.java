package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body of PATCH /api/profiles/{id}. Every field is optional: a missing field and an explicit null both mean "leave unchanged". */
public record LendingDeskProfilePatchRequest(
        @Pattern(regexp = LendingDeskProfilePatchRequest.NOT_BLANK, message = "must not be blank")
        @Size(max = 120)
        String name,

        @Pattern(regexp = LendingDeskProfilePatchRequest.NOT_BLANK, message = "must not be blank")
        @Email @Size(max = 254)
        String email,

        @Pattern(regexp = LendingDeskProfilePatchRequest.NOT_BLANK, message = "must not be blank")
        @Size(max = 1000)
        String equipmentSummary,

        @Size(min = 1, message = "must not be empty")
        List<@NotBlank @Size(max = 50) String> supportedCategories
) {
    /** At least one non-space character. Skipped when the field is null. */
    static final String NOT_BLANK = "(?s).*\\S.*";
}
