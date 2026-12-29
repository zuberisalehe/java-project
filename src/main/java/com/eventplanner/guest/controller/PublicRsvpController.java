package com.eventplanner.guest.controller;

import com.eventplanner.guest.dto.PublicRsvpDetailsResponse;
import com.eventplanner.guest.dto.PublicRsvpForm;
import com.eventplanner.guest.service.GuestService;
import jakarta.validation.Valid;
import com.eventplanner.shared.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PublicRsvpController {

    private final GuestService guestService;

    public PublicRsvpController(GuestService guestService) {
        this.guestService = guestService;
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String invitationNotFound(Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("error", "Invitation unavailable");
        model.addAttribute("message", "This RSVP link is no longer available. Please ask the event host for a new invitation. Kiungo hiki hakipatikani. Omba mwaliko mpya kwa mwandalizi.");
        return "error/error";
    }

    @GetMapping("/rsvp/{token}")
    public String showInvitation(
            @PathVariable String token,
            Model model) {
        PublicRsvpDetailsResponse details = guestService.getPublicRsvp(token);
        model.addAttribute("invitation", details);
        model.addAttribute("token", token);
        if (!model.containsAttribute("rsvpForm")) {
            PublicRsvpForm form = new PublicRsvpForm();
            form.setPartySize(details.partySize());
            if (details.status() != com.eventplanner.guest.entity.RsvpStatus.PENDING) {
                form.setStatus(details.status());
                form.setMessage(details.rsvpMessage());
            }
            model.addAttribute("rsvpForm", form);
        }
        return "guest/rsvp";
    }

    @PostMapping("/rsvp/{token}")
    public String submitRsvp(
            @PathVariable String token,
            @Valid @ModelAttribute("rsvpForm") PublicRsvpForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {
        PublicRsvpDetailsResponse details = guestService.getPublicRsvp(token);
        if (bindingResult.hasErrors()) {
            model.addAttribute("invitation", details);
            model.addAttribute("token", token);
            return "guest/rsvp";
        }
        guestService.submitPublicRsvp(token, form.toRequest());
        redirectAttributes.addFlashAttribute("submitted", true);
        return "redirect:/rsvp/" + token;
    }
}
