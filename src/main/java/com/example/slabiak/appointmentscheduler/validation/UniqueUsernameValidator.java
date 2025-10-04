package com.example.slabiak.appointmentscheduler.validation;

import com.example.slabiak.appointmentscheduler.service.UserService;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Autowired;

public class UniqueUsernameValidator implements ConstraintValidator<UniqueUsername, String> {

    @Autowired
    private UserService userService;

    @Override
    public void initialize(final UniqueUsername constraintAnnotation) {
    }

    @Override
    public boolean isValid(final String userName, final ConstraintValidatorContext context) {
        return !userService.userExists(userName).block();
    }

}