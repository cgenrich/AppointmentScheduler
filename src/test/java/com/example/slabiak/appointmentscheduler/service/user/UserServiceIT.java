package com.example.slabiak.appointmentscheduler.service.user;

import com.example.slabiak.appointmentscheduler.model.UserForm;
import com.example.slabiak.appointmentscheduler.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("integration-test")
public class UserServiceIT {

    @Autowired
    private UserService userService;

    @Autowired
    private TransactionalOperator transactionalOperator;

    @Test
    public void shouldSaveNewRetailCustomer() {
        UserForm userForm = prepareSampleUserForm();

        StepVerifier.create(userService.saveNewRetailCustomer(userForm)
                        .thenMany(userService.getAllRetailCustomers())
                        .collectList()
                        .as(transactionalOperator::transactional))
                .assertNext(allCustomers -> assertThat(allCustomers).hasSize(2))
                .verifyComplete();
    }

    private static UserForm prepareSampleUserForm() {
        UserForm userForm = new UserForm();
        userForm.setUserName("new_customer");
        userForm.setPassword("password123");
        userForm.setMatchingPassword("password123");
        userForm.setFirstName("John");
        userForm.setLastName("Doe");
        userForm.setEmail("john.doe@example.com");
        userForm.setMobile("123456789");
        userForm.setStreet("Main St");
        userForm.setPostcode("12-345");
        userForm.setCity("Anytown");
        return userForm;
    }
}