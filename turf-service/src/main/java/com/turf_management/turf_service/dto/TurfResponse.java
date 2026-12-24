package com.turf_management.turf_service.dto;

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
public class TurfResponse {

    private Long turfId;

    private String name;

    private String location;

    private Long ownerId;
}