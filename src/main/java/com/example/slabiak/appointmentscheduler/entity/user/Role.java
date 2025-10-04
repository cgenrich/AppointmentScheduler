package com.example.slabiak.appointmentscheduler.entity.user;

import com.example.slabiak.appointmentscheduler.entity.BaseEntity;
import org.springframework.data.relational.core.mapping.Table;


@Table(name = "roles")
public class Role extends BaseEntity {

    private String name;

    public Role() {
    }

    public Role(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }


}
