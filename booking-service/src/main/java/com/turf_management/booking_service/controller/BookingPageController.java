package com.turf_management.booking_service.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.turf_management.booking_service.client.TurfClient;
import com.turf_management.booking_service.dto.internal.TurfSlotResponse;

import lombok.RequiredArgsConstructor;

@Controller
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingPageController {

    private final TurfClient turfClient;

    @GetMapping("/page")
    public String showBookingPage(
            @RequestParam Long slotId,
            Model model) {

        TurfSlotResponse slot =
                turfClient.getSlotDetails(slotId);

        model.addAttribute("slot", slot);

        return "booking-page";
    }
}