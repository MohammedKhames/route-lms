package com.route.lms.common.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class EgyptianMobileValidator implements ConstraintValidator<EgyptianMobile, String> {

    private static final Pattern PATTERN = Pattern.compile("^01[0125][0-9]{8}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return PATTERN.matcher(value).matches();
    }
}