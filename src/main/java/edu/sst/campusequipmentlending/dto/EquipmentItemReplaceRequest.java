package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Body of PUT /api/listings/{id}: the full editable state, so every field is required. */
public record EquipmentItemReplaceRequest(
        @NotBlank @Size(max = 120)
        String assetName,

        @NotBlank @Size(max = 1000)
        String description,

        @NotEmpty
        List<@NotBlank @Size(max = 50) String> equipmentCategories,

        @NotNull
        Long ownerId
) {
}
