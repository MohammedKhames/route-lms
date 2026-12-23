package com.route.lms.user.dto;

import com.route.lms.common.validation.EgyptianMobile;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateInstructorRequest(

        @NotBlank
        @Size(min = 3, max = 100)
        String fullName,

        @NotBlank
        @Email
        @Size(max = 255)
        String email,

        @NotBlank
        @Size(min = 8, max = 72)
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9]).+$",
                message = "must contain at least one letter and one digit")
        String password,

        @EgyptianMobile
        String phone
) {
}