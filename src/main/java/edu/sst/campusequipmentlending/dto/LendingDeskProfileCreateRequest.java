package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body of POST /api/profiles. The ID is generated, so it is not accepted here. */
public record LendingDeskProfileCreateRequest(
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
