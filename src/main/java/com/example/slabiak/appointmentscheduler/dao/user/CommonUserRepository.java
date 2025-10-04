package com.example.slabiak.appointmentscheduler.dao.user;

import com.example.slabiak.appointmentscheduler.entity.user.User;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.NoRepositoryBean;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@NoRepositoryBean
public interface CommonUserRepository<T extends User> extends R2dbcRepository<T, Integer> {

    Mono<T> findByUserName(String userName);

    @Query("SELECT u.* FROM users u INNER JOIN user_roles ur ON u.id = ur.user_id INNER JOIN roles r ON ur.role_id = r.id WHERE r.name = :roleName")
    Flux<T> findByRoleName(@Param("roleName") String roleName);
}
