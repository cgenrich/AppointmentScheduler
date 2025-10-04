package com.example.slabiak.appointmentscheduler.service.work;

import com.example.slabiak.appointmentscheduler.dao.WorkRepository;
import com.example.slabiak.appointmentscheduler.entity.Work;
import com.example.slabiak.appointmentscheduler.service.UserService;
import com.example.slabiak.appointmentscheduler.service.impl.WorkServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class WorkServiceTest {

    @Mock
    private WorkRepository workRepository;

    @Mock
    private UserService userService;

    @InjectMocks
    private WorkServiceImpl workService;

    private Work work;
    private List<Work> works;

    @BeforeEach
    public void initObjects() {
        work = new Work();
        work.setId(1);
        works = Collections.singletonList(work);
    }

    @Test
    public void shouldSaveWork() {
        when(workRepository.save(any(Work.class))).thenReturn(Mono.just(work));
        StepVerifier.create(workService.createNewWork(work))
                .verifyComplete();
        verify(workRepository, times(1)).save(work);
    }

    @Test
    public void shouldFindWorkById() {
        when(workRepository.findById(1)).thenReturn(Mono.just(work));
        StepVerifier.create(workService.getWorkById(1))
                .expectNext(work)
                .verifyComplete();
        verify(workRepository, times(1)).findById(1);
    }

    @Test
    public void shouldFindAllWorks() {
        when(workRepository.findAll()).thenReturn(Flux.fromIterable(works));
        StepVerifier.create(workService.getAllWorks())
                .expectNextSequence(works)
                .verifyComplete();
        verify(workRepository, times(1)).findAll();
    }

    @Test
    public void shouldDeleteWorkById() {
        when(workRepository.deleteById(1)).thenReturn(Mono.empty());
        StepVerifier.create(workService.deleteWorkById(1))
                .verifyComplete();
        verify(workRepository).deleteById(1);
    }
}