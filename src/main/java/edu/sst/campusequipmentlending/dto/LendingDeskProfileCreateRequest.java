package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of POST /api/profiles. The ID is generated, so it is not accepted here. */
public record LendingDeskProfileCreateRequest(
        @NotBlank @Size(min = 2, max = 100)
        String name,

        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank @Size(min = 5, max = 1000)
        String equipmentSummary,

        @NotNull @Size(max = 10)
        List<@NotBlank @Size(max = 40) String> supportedCategories
) {
    public LendingDeskProfileCreateRequest {
        name = RequestText.trim(name);
        email = RequestText.trim(email);
        equipmentSummary = RequestText.trim(equipmentSummary);
        supportedCategories = RequestText.trimAll(supportedCategories);
    }
}
