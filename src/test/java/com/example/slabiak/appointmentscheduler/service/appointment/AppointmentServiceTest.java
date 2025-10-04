package com.example.slabiak.appointmentscheduler.service.appointment;

import com.example.slabiak.appointmentscheduler.dao.AppointmentRepository;
import com.example.slabiak.appointmentscheduler.entity.Appointment;
import com.example.slabiak.appointmentscheduler.entity.Work;
import com.example.slabiak.appointmentscheduler.entity.WorkingPlan;
import com.example.slabiak.appointmentscheduler.entity.user.customer.Customer;
import com.example.slabiak.appointmentscheduler.entity.user.provider.Provider;
import com.example.slabiak.appointmentscheduler.service.JwtTokenService;
import com.example.slabiak.appointmentscheduler.service.NotificationService;
import com.example.slabiak.appointmentscheduler.service.UserService;
import com.example.slabiak.appointmentscheduler.service.WorkService;
import com.example.slabiak.appointmentscheduler.service.impl.AppointmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private WorkService workService;

    @Mock
    private UserService userService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private JwtTokenService jwtTokenService;

    @InjectMocks
    private AppointmentServiceImpl appointmentService;

    private int customerId;
    private int providerId;
    private int workId;
    private Appointment appointment;
    private List<Appointment> appointments;
    private int appointmentId;
    private Work work;
    private Provider provider;
    private Customer customer;

    @BeforeEach
    public void initObjects() {
        customerId = 1;
        providerId = 2;
        workId = 3;
        work = new Work();
        work.setId(workId);
        work.setDuration(60);
        provider = new Provider();
        provider.setId(providerId);
        provider.setWorkingPlan(WorkingPlan.generateDefaultWorkingPlan());
        customer = new Customer();
        customer.setId(customerId);
        appointment = new Appointment();
        appointmentId = 1;
        appointment.setId(appointmentId);
        appointments = new ArrayList<>();
        appointments.add(appointment);
    }

    @Test
    public void shouldBookAppointmentWhenAllConditionsMet() {
        LocalDateTime startOfNewAppointment = LocalDateTime.of(2019, 1, 1, 6, 0);

        when(workService.isWorkForCustomer(workId, customerId)).thenReturn(Mono.just(true));
        when(workService.getWorkById(workId)).thenReturn(Mono.just(work));
        when(userService.getProviderById(providerId)).thenReturn(Mono.just(provider));
        when(userService.getCustomerById(customerId)).thenReturn(Mono.just(customer));
        when(appointmentRepository.findByProviderIdAndStartBetween(anyInt(), any(), any())).thenReturn(Flux.empty());
        when(appointmentRepository.findByCustomerIdAndStartBetween(anyInt(), any(), any())).thenReturn(Flux.empty());
        when(appointmentRepository.save(any(Appointment.class))).thenReturn(Mono.just(appointment));
        when(notificationService.newNewAppointmentScheduledNotification(any(Appointment.class), anyBoolean())).thenReturn(Mono.empty());

        StepVerifier.create(appointmentService.createNewAppointment(workId, providerId, customerId, startOfNewAppointment))
                .verifyComplete();

        ArgumentCaptor<Appointment> argumentCaptor = ArgumentCaptor.forClass(Appointment.class);
        verify(appointmentRepository, times(1)).save(argumentCaptor.capture());
    }

    @Test
    public void shouldNotBookAppointmentWhenAppointmentStartIsNotWithinProviderWorkingHours() {
        LocalDateTime startOfNewAppointment = LocalDateTime.of(2019, 1, 1, 5, 59);

        when(workService.isWorkForCustomer(workId, customerId)).thenReturn(Mono.just(true));
        when(workService.getWorkById(workId)).thenReturn(Mono.just(work));
        when(userService.getProviderById(providerId)).thenReturn(Mono.just(provider));
        when(appointmentRepository.findByProviderIdAndStartBetween(anyInt(), any(), any())).thenReturn(Flux.empty());
        when(appointmentRepository.findByCustomerIdAndStartBetween(anyInt(), any(), any())).thenReturn(Flux.empty());


        StepVerifier.create(appointmentService.createNewAppointment(workId, providerId, customerId, startOfNewAppointment))
                .expectError(RuntimeException.class)
                .verify();
    }

    @Test
    public void shouldNotBookNewAppointmentWhenCollidingWithProviderAlreadyBookedAppointments() {
        LocalDateTime startOfNewAppointment = LocalDateTime.of(2019, 1, 1, 6, 0);

        Appointment existingAppointment = new Appointment();
        LocalDateTime startOfExistingAppointment = LocalDateTime.of(2019, 1, 1, 6, 0);
        LocalDateTime endOfExistingAppointment = LocalDateTime.of(2019, 1, 1, 7, 0);
        existingAppointment.setStart(startOfExistingAppointment);
        existingAppointment.setEnd(endOfExistingAppointment);

        when(workService.isWorkForCustomer(workId, customerId)).thenReturn(Mono.just(true));
        when(appointmentRepository.findByProviderIdAndStartBetween(providerId, startOfNewAppointment.toLocalDate().atStartOfDay(), startOfNewAppointment.toLocalDate().atStartOfDay().plusDays(1))).thenReturn(Flux.just(existingAppointment));
        when(workService.getWorkById(workId)).thenReturn(Mono.just(work));
        when(userService.getProviderById(providerId)).thenReturn(Mono.just(provider));
        when(appointmentRepository.findByCustomerIdAndStartBetween(anyInt(), any(), any())).thenReturn(Flux.empty());

        StepVerifier.create(appointmentService.createNewAppointment(workId, providerId, customerId, startOfNewAppointment))
                .expectError(RuntimeException.class)
                .verify();
    }

    @Test
    public void shouldNotBookNewAppointmentWhenCollidingWithCustomerAlreadyBookedAppointments() {
        LocalDateTime startOfNewAppointment = LocalDateTime.of(2019, 1, 1, 6, 0);

        Appointment existingAppointment = new Appointment();
        LocalDateTime startOfExistingAppointment = LocalDateTime.of(2019, 1, 1, 6, 0);
        LocalDateTime endOfExistingAppointment = LocalDateTime.of(2019, 1, 1, 7, 0);
        existingAppointment.setStart(startOfExistingAppointment);
        existingAppointment.setEnd(endOfExistingAppointment);

        when(workService.isWorkForCustomer(workId, customerId)).thenReturn(Mono.just(true));
        when(appointmentRepository.findByCustomerIdAndStartBetween(customerId, startOfNewAppointment.toLocalDate().atStartOfDay(), startOfNewAppointment.toLocalDate().atStartOfDay().plusDays(1))).thenReturn(Flux.just(existingAppointment));
        when(workService.getWorkById(workId)).thenReturn(Mono.just(work));
        when(userService.getProviderById(providerId)).thenReturn(Mono.just(provider));
        when(appointmentRepository.findByProviderIdAndStartBetween(anyInt(), any(), any())).thenReturn(Flux.empty());

        StepVerifier.create(appointmentService.createNewAppointment(workId, providerId, customerId, startOfNewAppointment))
                .expectError(RuntimeException.class)
                .verify();
    }

    @Test
    public void shouldFindAppointmentById() {
        when(appointmentRepository.findById(1)).thenReturn(Mono.just(appointment));

        StepVerifier.create(appointmentService.getAppointmentByIdWithAuthorization(1))
                .assertNext(found -> assertEquals(appointment.getId(), found.getId()))
                .verifyComplete();

        verify(appointmentRepository, times(1)).findById(1);
    }

    @Test
    public void shouldFindAllAppointments() {
        when(appointmentRepository.findAll()).thenReturn(Flux.fromIterable(appointments));

        StepVerifier.create(appointmentService.getAllAppointments())
                .expectNextSequence(appointments)
                .verifyComplete();

        verify(appointmentRepository).findAll();
    }

    @Test
    public void shouldDeleteAppointmentById() {
        when(appointmentRepository.deleteById(1)).thenReturn(Mono.empty());

        StepVerifier.create(appointmentService.deleteAppointmentById(1))
                .verifyComplete();

        verify(appointmentRepository).deleteById(1);
    }
}