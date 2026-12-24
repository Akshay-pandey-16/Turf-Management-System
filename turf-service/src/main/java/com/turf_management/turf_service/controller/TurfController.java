package com.turf_management.turf_service.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.turf_management.turf_service.dto.TimeSlotRequest;
import com.turf_management.turf_service.dto.TimeSlotResponse;
import com.turf_management.turf_service.dto.TurfRequest;
import com.turf_management.turf_service.dto.TurfResponse;
import com.turf_management.turf_service.dto.UpdateSlotStatusRequest;
import com.turf_management.turf_service.exception.InvalidTokenClaimsException;
import com.turf_management.turf_service.service.TurfService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/turfs")
@RequiredArgsConstructor
public class TurfController {

    private final TurfService turfService;

    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @PostMapping
    public ResponseEntity<TurfResponse> addTurf(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TurfRequest request) {

        Long accountId = extractAccountId(jwt);

        TurfResponse response =
                turfService.addTurf(accountId, request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    @GetMapping("/{turfId}")
    public ResponseEntity<TurfResponse> getTurfById(
            @PathVariable Long turfId) {

        return ResponseEntity.ok(
                turfService.getTurfById(turfId)
        );
    }

    @GetMapping
    public ResponseEntity<List<TurfResponse>> getAllTurfs() {

        return ResponseEntity.ok(
                turfService.getAllTurfs()
        );
    }

    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @PutMapping("/{turfId}")
    public ResponseEntity<TurfResponse> updateTurf(
            @PathVariable Long turfId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TurfRequest request) {

        Long accountId = extractAccountId(jwt);
        String role = jwt.getClaimAsString("role");

        TurfResponse response =
                turfService.updateTurf(
                        turfId,
                        accountId,
                        role,
                        request
                );

        return ResponseEntity.ok(response);
    }

    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @DeleteMapping("/{turfId}")
    public ResponseEntity<Void> deleteTurf(
            @PathVariable Long turfId,
            @AuthenticationPrincipal Jwt jwt) {

        Long accountId = extractAccountId(jwt);
        String role = jwt.getClaimAsString("role");

        turfService.deleteTurf(
                turfId,
                accountId,
                role
        );

        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @PostMapping("/{turfId}/slots")
    public ResponseEntity<TimeSlotResponse> addSlot(
            @PathVariable Long turfId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody TimeSlotRequest request) {

        Long accountId = extractAccountId(jwt);
        String role = jwt.getClaimAsString("role");

        TimeSlotResponse response =
                turfService.addSlot(
                        turfId,
                        accountId,
                        role,
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
    
    

    

    @GetMapping("/{turfId}/slots")
    public ResponseEntity<List<TimeSlotResponse>>
            getAvailableSlots(
                    @PathVariable Long turfId,
                    @RequestParam
                    @DateTimeFormat(
                        iso = DateTimeFormat.ISO.DATE
                    )
                    LocalDate date) {

        return ResponseEntity.ok(
                turfService.getAvailableSlots(
                        turfId,
                        date
                )
        );
    }

    
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @PatchMapping("/{turfId}/slots/{slotId}/status")
    public ResponseEntity<TimeSlotResponse> updateSlotStatus(
            @PathVariable Long turfId,
            @PathVariable Long slotId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody
            UpdateSlotStatusRequest request) {
    	
    	return changeSlotStatus(turfId, slotId, jwt, request);
    }
    
//    @PatchMapping("/{turfId}/slots/{slotId}/book")
//    public ResponseEntity<TimeSlotResponse> bookSlot(
//            @PathVariable Long turfId,
//            @PathVariable Long slotId,
//            @AuthenticationPrincipal Jwt jwt,
//            @Valid @RequestBody
//            UpdateSlotStatusRequest request) {
//    	return changeSlotStatus(turfId, slotId, jwt, request);
//    }
//    
//    
    private ResponseEntity<TimeSlotResponse> changeSlotStatus(
            Long turfId,
            Long slotId,
            Jwt jwt,
            
            UpdateSlotStatusRequest request) {

        Long accountId = extractAccountId(jwt);
        String role = jwt.getClaimAsString("role");

        TimeSlotResponse response =
                turfService.updateSlotStatus(
                        turfId,
                        slotId,
                        accountId,
                        role,
                        request
                );

        return ResponseEntity.ok(response);
    }
    
    
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @DeleteMapping("/{turfId}/slots/{slotId}")
    public ResponseEntity<Void> deleteSlot(
            @PathVariable Long turfId,
            @PathVariable Long slotId,
            @AuthenticationPrincipal Jwt jwt) {

        Long accountId = extractAccountId(jwt);
        String role = jwt.getClaimAsString("role");

        turfService.deleteSlot(
                turfId,
                slotId,
                accountId,
                role
        );

        return ResponseEntity
                .noContent()
                .build();
    }
    
    
    private Long extractAccountId(Jwt jwt) {

        Object accountIdClaim =
                jwt.getClaim("accountId");

        if (accountIdClaim == null) {
            throw new InvalidTokenClaimsException(
                    "Authenticated token does not contain an account ID"
            );
        }

        if (accountIdClaim instanceof Number number) {
            return number.longValue();
        }

        try {
            return Long.valueOf(
                    accountIdClaim.toString()
            );
        } catch (NumberFormatException exception) {
            throw new InvalidTokenClaimsException(
                    "Authenticated token contains an invalid account ID"
            );
        }
    }
}