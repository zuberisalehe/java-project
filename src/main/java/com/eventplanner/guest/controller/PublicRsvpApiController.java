package com.eventplanner.guest.controller;

import com.eventplanner.guest.dto.PublicRsvpDetailsResponse;
import com.eventplanner.guest.dto.PublicRsvpSubmitResponse;
import com.eventplanner.guest.dto.RsvpSubmitRequest;
import com.eventplanner.guest.service.GuestService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/rsvp")
public class PublicRsvpApiController {

    private final GuestService guestService;

    public PublicRsvpApiController(GuestService guestService) {
        this.guestService = guestService;
    }

    @GetMapping("/{token}")
    public PublicRsvpDetailsResponse getInvitation(@PathVariable String token) {
        return guestService.getPublicRsvp(token);
    }

    @PostMapping("/{token}")
    public PublicRsvpSubmitResponse submitRsvp(
            @PathVariable String token,
            @Valid @RequestBody RsvpSubmitRequest request) {
        return guestService.submitPublicRsvp(token, request);
    }
}
