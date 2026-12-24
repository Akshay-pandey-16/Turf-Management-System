package com.turf_management.turf_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TurfRequest {

    @NotBlank(message = "Turf name is required")
    @Size(
            min = 3,
            max = 100,
            message = "Turf name must contain between 3 and 100 characters"
    )
    private String name;

    @NotBlank(message = "Turf location is required")
    @Size(
            min = 3,
            max = 255,
            message = "Turf location must contain between 3 and 255 characters"
    )
    private String location;
}