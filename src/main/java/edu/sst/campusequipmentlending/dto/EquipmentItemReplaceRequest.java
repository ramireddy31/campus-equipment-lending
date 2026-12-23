package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Body of PUT /api/listings/{id}: the full editable state, so every field is required. */
public record EquipmentItemReplaceRequest(
        @NotBlank @Size(min = 2, max = 100)
        String assetName,

        @NotBlank @Size(min = 5, max = 1000)
        String description,

        @NotNull @Size(max = 10)
        List<@NotBlank @Size(max = 40) String> equipmentCategories,

        @NotNull @Positive
        Long ownerId
) {
    public EquipmentItemReplaceRequest {
        assetName = RequestText.trim(assetName);
        description = RequestText.trim(description);
        equipmentCategories = RequestText.trimAll(equipmentCategories);
    }
}
