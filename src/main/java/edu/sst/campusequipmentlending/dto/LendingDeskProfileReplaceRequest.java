package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of PUT /api/profiles/{id}: the full editable state, so every field is required. */
public record LendingDeskProfileReplaceRequest(
        @NotBlank @Size(min = 2, max = 100)
        String name,

        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank @Size(min = 5, max = 1000)
        String equipmentSummary,

        @NotNull @Size(max = 10)
        List<@NotBlank @Size(max = 40) String> supportedCategories
) {
    public LendingDeskProfileReplaceRequest {
        name = RequestText.trim(name);
        email = RequestText.trim(email);
        equipmentSummary = RequestText.trim(equipmentSummary);
        supportedCategories = RequestText.trimAll(supportedCategories);
    }
}
