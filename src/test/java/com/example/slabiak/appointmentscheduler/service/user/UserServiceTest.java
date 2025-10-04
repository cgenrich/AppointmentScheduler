package com.example.slabiak.appointmentscheduler.service.user;

import com.example.slabiak.appointmentscheduler.dao.user.UserRepository;
import com.example.slabiak.appointmentscheduler.entity.user.User;
import com.example.slabiak.appointmentscheduler.model.ChangePasswordForm;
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

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private int userId;
    private String password;
    private String passwordEncoded;
    private String userName;
    private String newPassword;
    private User user;

    @BeforeEach
    public void initObjects() {
        userId = 1;
        passwordEncoded = "encodedpass";
        userName = "username";
        password = "password";
        newPassword = "newpassword";
        user = new User();
        user.setId(userId);
        user.setUserName(userName);
    }

    @Test
    public void shouldFindUserById() {
        when(userRepository.findById(userId)).thenReturn(Mono.just(user));
        StepVerifier.create(userService.getUserById(userId))
                .expectNext(user)
                .verifyComplete();
        verify(userRepository, times(1)).findById(userId);
    }

    @Test
    public void shouldUpdateUserPassword() {
        when(userRepository.findById(userId)).thenReturn(Mono.just(new User()));
        when(userRepository.save(any(User.class))).thenReturn(Mono.just(new User()));
        ChangePasswordForm changePasswordForm = new ChangePasswordForm(userId);

        StepVerifier.create(userService.updateUserPassword(changePasswordForm))
                .verifyComplete();

        verify(userRepository, times(1)).findById(userId);
        verify(userRepository, times(1)).save(any(User.class));
    }

    @Test
    public void shouldEncodeUserPasswordWhileUpdate() {
        User userToBeUpdated = new User();
        userToBeUpdated.setPassword(password);
        when(userRepository.findById(userId)).thenReturn(Mono.just(userToBeUpdated));
        when(passwordEncoder.encode(newPassword)).thenReturn(passwordEncoded);
        when(userRepository.save(any(User.class))).thenReturn(Mono.just(userToBeUpdated));

        ChangePasswordForm changePasswordForm = new ChangePasswordForm(userId);
        changePasswordForm.setCurrentPassword(password);
        changePasswordForm.setPassword(newPassword);

        StepVerifier.create(userService.updateUserPassword(changePasswordForm))
                .verifyComplete();

        ArgumentCaptor<User> argumentCaptor = ArgumentCaptor.forClass(User.class);
        verify(passwordEncoder, times(1)).encode(newPassword);
        verify(userRepository).save(argumentCaptor.capture());
        assertEquals(passwordEncoded, argumentCaptor.getValue().getPassword());
    }

    @Test
    public void shouldFindUserByUsername() {
        when(userRepository.findByUserName(userName)).thenReturn(Mono.just(user));
        StepVerifier.create(userService.getUserByUsername(userName))
                .expectNext(user)
                .verifyComplete();
        verify(userRepository, times(1)).findByUserName(userName);
    }


    @Test
    public void shouldFindAllUsers() {
        List<User> users = new ArrayList<>();
        users.add(new User());
        users.add(new User());
        when(userRepository.findAll()).thenReturn(Flux.fromIterable(users));

        StepVerifier.create(userService.getAllUsers())
                .expectNextCount(2)
                .verifyComplete();

        verify(userRepository, times(1)).findAll();
    }

    @Test
    public void shouldDeleteUserById() {
        when(userRepository.deleteById(userId)).thenReturn(Mono.empty());
        StepVerifier.create(userService.deleteUserById(userId))
                .verifyComplete();
        verify(userRepository).deleteById(userId);
    }
}