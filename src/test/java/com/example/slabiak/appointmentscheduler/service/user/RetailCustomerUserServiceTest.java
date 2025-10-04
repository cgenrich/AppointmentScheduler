package com.example.slabiak.appointmentscheduler.service.user;

import com.example.slabiak.appointmentscheduler.dao.RoleRepository;
import com.example.slabiak.appointmentscheduler.dao.user.customer.RetailCustomerRepository;
import com.example.slabiak.appointmentscheduler.entity.user.Role;
import com.example.slabiak.appointmentscheduler.entity.user.customer.RetailCustomer;
import com.example.slabiak.appointmentscheduler.model.UserForm;
import com.example.slabiak.appointmentscheduler.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Collection;
import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RetailCustomerUserServiceTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private RetailCustomerRepository retailCustomerRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private UserForm retailUserForm;
    private int userId;
    private String password;
    private String passwordEncoded;
    private String roleNameCustomer;
    private String roleNameRetailCustomer;
    private Role roleCustomer;
    private Role roleRetailCustomer;
    private Collection<Role> retailCustomerRoles;

    @BeforeEach
    public void initObjects() {
        userId = 1;
        String userName = "username";
        password = "password";
        String matchingPassword = "password";
        String firstName = "firstname";
        String lastName = "lastname";
        String email = "email@example.com";
        String mobile = "123456789";
        String street = "street";
        String postcode = "12-345";
        String city = "city";
        passwordEncoded = "xxxx";

        retailUserForm = new UserForm();
        retailUserForm.setUserName(userName);
        retailUserForm.setPassword(password);
        retailUserForm.setMatchingPassword(matchingPassword);
        retailUserForm.setFirstName(firstName);
        retailUserForm.setLastName(lastName);
        retailUserForm.setEmail(email);
        retailUserForm.setMobile(mobile);
        retailUserForm.setStreet(street);
        retailUserForm.setPostcode(postcode);
        retailUserForm.setCity(city);
        retailUserForm.setId(userId);

        roleNameCustomer = "ROLE_CUSTOMER";
        roleNameRetailCustomer = "ROLE_CUSTOMER_RETAIL";
        roleCustomer = new Role(roleNameCustomer);
        roleRetailCustomer = new Role(roleNameRetailCustomer);
        retailCustomerRoles = new HashSet<>();
        retailCustomerRoles.add(roleCustomer);
        retailCustomerRoles.add(roleRetailCustomer);
    }

    @Test
    public void shouldSaveNewRetailCustomer() {
        when(roleRepository.findByName(anyString())).thenReturn(Mono.just(new Role()));
        when(retailCustomerRepository.save(any(RetailCustomer.class))).thenReturn(Mono.just(new RetailCustomer()));

        StepVerifier.create(userService.saveNewRetailCustomer(retailUserForm))
                .verifyComplete();

        verify(retailCustomerRepository, times(1)).save(any(RetailCustomer.class));
    }

    @Test
    public void shouldEncodePasswordWhenForNewRetailCustomer() {
        when(passwordEncoder.encode(password)).thenReturn(passwordEncoded);
        when(roleRepository.findByName(anyString())).thenReturn(Mono.just(new Role()));
        when(retailCustomerRepository.save(any(RetailCustomer.class))).thenReturn(Mono.just(new RetailCustomer()));

        ArgumentCaptor<RetailCustomer> argumentCaptor = ArgumentCaptor.forClass(RetailCustomer.class);
        StepVerifier.create(userService.saveNewRetailCustomer(retailUserForm))
                .verifyComplete();

        verify(retailCustomerRepository).save(argumentCaptor.capture());
        assertEquals(passwordEncoded, argumentCaptor.getValue().getPassword());
    }

    @Test
    public void userFormDataShouldMatchRetailCustomerObject() {
        when(roleRepository.findByName(anyString())).thenReturn(Mono.just(new Role()));
        when(retailCustomerRepository.save(any(RetailCustomer.class))).thenReturn(Mono.just(new RetailCustomer()));

        ArgumentCaptor<RetailCustomer> argumentCaptor = ArgumentCaptor.forClass(RetailCustomer.class);
        StepVerifier.create(userService.saveNewRetailCustomer(retailUserForm))
                .verifyComplete();

        verify(retailCustomerRepository).save(argumentCaptor.capture());
        assertEquals(retailUserForm.getUserName(), argumentCaptor.getValue().getUserName());
        assertEquals(retailUserForm.getFirstName(), argumentCaptor.getValue().getFirstName());
        assertEquals(retailUserForm.getLastName(), argumentCaptor.getValue().getLastName());
        assertEquals(retailUserForm.getEmail(), argumentCaptor.getValue().getEmail());
        assertEquals(retailUserForm.getMobile(), argumentCaptor.getValue().getMobile());
        assertEquals(retailUserForm.getStreet(), argumentCaptor.getValue().getStreet());
        assertEquals(retailUserForm.getCity(), argumentCaptor.getValue().getCity());
        assertEquals(retailUserForm.getPostcode(), argumentCaptor.getValue().getPostcode());
    }

    @Test
    public void shouldAssignTwoRolesForRetailCustomer() {
        when(roleRepository.findByName(roleNameRetailCustomer)).thenReturn(Mono.just(roleRetailCustomer));
        when(roleRepository.findByName(roleNameCustomer)).thenReturn(Mono.just(roleCustomer));
        when(retailCustomerRepository.save(any(RetailCustomer.class))).thenReturn(Mono.just(new RetailCustomer()));

        ArgumentCaptor<RetailCustomer> argumentCaptor = ArgumentCaptor.forClass(RetailCustomer.class);
        StepVerifier.create(userService.saveNewRetailCustomer(retailUserForm))
                .verifyComplete();

        verify(retailCustomerRepository).save(argumentCaptor.capture());
        assertEquals(2, argumentCaptor.getValue().getRoles().size());
    }

    @Test
    public void shouldAssignCorrectRolesForRetailCustomer() {
        when(roleRepository.findByName(roleNameRetailCustomer)).thenReturn(Mono.just(roleRetailCustomer));
        when(roleRepository.findByName(roleNameCustomer)).thenReturn(Mono.just(roleCustomer));
        when(retailCustomerRepository.save(any(RetailCustomer.class))).thenReturn(Mono.just(new RetailCustomer()));

        ArgumentCaptor<RetailCustomer> argumentCaptor = ArgumentCaptor.forClass(RetailCustomer.class);
        StepVerifier.create(userService.saveNewRetailCustomer(retailUserForm))
                .verifyComplete();

        verify(retailCustomerRepository).save(argumentCaptor.capture());
        assertTrue(argumentCaptor.getValue().hasRole(roleNameRetailCustomer));
        assertTrue(argumentCaptor.getValue().hasRole(roleNameCustomer));
    }

    @Test
    public void shouldUpdateRetailCustomerProfileData() {
        RetailCustomer customerToBeUpdated = new RetailCustomer();
        customerToBeUpdated.setId(userId);
        when(retailCustomerRepository.findById(userId)).thenReturn(Mono.just(customerToBeUpdated));
        when(retailCustomerRepository.save(any(RetailCustomer.class))).thenReturn(Mono.just(customerToBeUpdated));

        ArgumentCaptor<RetailCustomer> argumentCaptor = ArgumentCaptor.forClass(RetailCustomer.class);
        StepVerifier.create(userService.updateRetailCustomerProfile(retailUserForm))
                .verifyComplete();

        verify(retailCustomerRepository).save(argumentCaptor.capture());
        assertEquals(retailUserForm.getFirstName(), argumentCaptor.getValue().getFirstName());
        assertEquals(retailUserForm.getLastName(), argumentCaptor.getValue().getLastName());
        assertEquals(retailUserForm.getEmail(), argumentCaptor.getValue().getEmail());
        assertEquals(retailUserForm.getMobile(), argumentCaptor.getValue().getMobile());
        assertEquals(retailUserForm.getStreet(), argumentCaptor.getValue().getStreet());
        assertEquals(retailUserForm.getCity(), argumentCaptor.getValue().getCity());
        assertEquals(retailUserForm.getPostcode(), argumentCaptor.getValue().getPostcode());
    }

    @Test
    public void shouldNotAffectUsernameAndPasswordAndRolesWhileRetailCustomerProfileUpdate() {
        RetailCustomer customerToBeUpdated = new RetailCustomer();
        String currentUsername = "username2";
        String currentPassword = "password2";
        customerToBeUpdated.setUserName(currentUsername);
        customerToBeUpdated.setPassword(currentPassword);
        customerToBeUpdated.setRoles(retailCustomerRoles);
        when(retailCustomerRepository.findById(userId)).thenReturn(Mono.just(customerToBeUpdated));
        when(retailCustomerRepository.save(any(RetailCustomer.class))).thenReturn(Mono.just(customerToBeUpdated));

        ArgumentCaptor<RetailCustomer> argumentCaptor = ArgumentCaptor.forClass(RetailCustomer.class);
        StepVerifier.create(userService.updateRetailCustomerProfile(retailUserForm))
                .verifyComplete();

        verify(retailCustomerRepository).save(argumentCaptor.capture());
        assertEquals(currentUsername, argumentCaptor.getValue().getUserName());
        assertEquals(currentPassword, argumentCaptor.getValue().getPassword());
        assertEquals(retailCustomerRoles, argumentCaptor.getValue().getRoles());
    }

    @Test
    public void shouldFindRetailCustomerById() {
        RetailCustomer retailCustomer = new RetailCustomer();
        retailCustomer.setId(userId);
        when(retailCustomerRepository.findById(userId)).thenReturn(Mono.just(retailCustomer));

        StepVerifier.create(userService.getRetailCustomerById(userId))
                .expectNext(retailCustomer)
                .verifyComplete();

        verify(retailCustomerRepository, times(1)).findById(userId);
    }
}