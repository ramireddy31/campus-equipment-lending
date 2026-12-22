package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body of PUT /api/profiles/{id}: the full editable state, so every field is required. */
public record LendingDeskProfileReplaceRequest(
        @NotBlank @Size(max = 120)
        String name,

        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank @Size(max = 1000)
        String equipmentSummary,

        @NotEmpty
        List<@NotBlank @Size(max = 50) String> supportedCategories
) {
}
