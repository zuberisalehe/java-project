package com.eventplanner.guest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Thymeleaf form-backing object for creating or editing a guest.
 */
public class GuestForm {

    @NotBlank(message = "Guest name is required")
    @Size(max = 120, message = "Guest name must not exceed 120 characters")
    private String fullName;

    @Pattern(regexp = "^$|^(?:\\+255|0)[67]\\d{8}$",
            message = "Phone must be a valid Tanzanian mobile number (+2556/7XXXXXXXX or 06/7XXXXXXXX)")
    private String phone;

    @Email(message = "Please provide a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    private String email;

    @Min(value = 1, message = "Party size must be at least 1")
    @Max(value = 20, message = "Party size must not exceed 20")
    private Integer partySize = 1;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Integer getPartySize() { return partySize; }
    public void setPartySize(Integer partySize) { this.partySize = partySize; }

    /**
     * Converts this form into an immutable {@link GuestRequest}.
     *
     * @return API-compatible guest request
     */
    public GuestRequest toRequest() {
        return new GuestRequest(fullName, phone, email, partySize);
    }
}
