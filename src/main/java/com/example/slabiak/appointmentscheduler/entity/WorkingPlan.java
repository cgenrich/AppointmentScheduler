package com.example.slabiak.appointmentscheduler.entity;

import com.example.slabiak.appointmentscheduler.entity.user.provider.Provider;
import com.example.slabiak.appointmentscheduler.model.DayPlan;
import com.example.slabiak.appointmentscheduler.model.TimePeroid;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Table;

import java.io.IOException;
import java.time.LocalTime;

@Table("working_plans")
public class WorkingPlan {

    @Id
    private int id;

    @Transient
    private Provider provider;

    private String mondayJson;
    private String tuesdayJson;
    private String wednesdayJson;
    private String thursdayJson;
    private String fridayJson;
    private String saturdayJson;
    private String sundayJson;

    @Transient
    private final ObjectMapper objectMapper;

    public WorkingPlan() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Provider getProvider() {
        return provider;
    }

    public void setProvider(Provider provider) {
        this.provider = provider;
    }

    public DayPlan getDay(String day) {
        switch (day.toLowerCase()) {
            case "monday":
                return getMonday();
            case "tuesday":
                return getTuesday();
            case "wednesday":
                return getWednesday();
            case "thursday":
                return getThursday();
            case "friday":
                return getFriday();
            case "saturday":
                return getSaturday();
            case "sunday":
                return getSunday();
            default:
                return null;
        }
    }

    public void setDay(String day, DayPlan dayPlan) {
        switch (day.toLowerCase()) {
            case "monday":
                setMonday(dayPlan);
                break;
            case "tuesday":
                setTuesday(dayPlan);
                break;
            case "wednesday":
                setWednesday(dayPlan);
                break;
            case "thursday":
                setThursday(dayPlan);
                break;
            case "friday":
                setFriday(dayPlan);
                break;
            case "saturday":
                setSaturday(dayPlan);
                break;
            case "sunday":
                setSunday(dayPlan);
                break;
        }
    }

    public DayPlan getMonday() {
        return deserialize(mondayJson);
    }

    public void setMonday(DayPlan monday) {
        this.mondayJson = serialize(monday);
    }

    public DayPlan getTuesday() {
        return deserialize(tuesdayJson);
    }

    public void setTuesday(DayPlan tuesday) {
        this.tuesdayJson = serialize(tuesday);
    }

    public DayPlan getWednesday() {
        return deserialize(wednesdayJson);
    }

    public void setWednesday(DayPlan wednesday) {
        this.wednesdayJson = serialize(wednesday);
    }

    public DayPlan getThursday() {
        return deserialize(thursdayJson);
    }

    public void setThursday(DayPlan thursday) {
        this.thursdayJson = serialize(thursday);
    }

    public DayPlan getFriday() {
        return deserialize(fridayJson);
    }

    public void setFriday(DayPlan friday) {
        this.fridayJson = serialize(friday);
    }

    public DayPlan getSaturday() {
        return deserialize(saturdayJson);
    }

    public void setSaturday(DayPlan saturday) {
        this.saturdayJson = serialize(saturday);
    }

    public DayPlan getSunday() {
        return deserialize(sundayJson);
    }

    public void setSunday(DayPlan sunday) {
        this.sundayJson = serialize(sunday);
    }

    private String serialize(DayPlan dayPlan) {
        try {
            return objectMapper.writeValueAsString(dayPlan);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize DayPlan", e);
        }
    }

    private DayPlan deserialize(String json) {
        if (json == null) {
            return new DayPlan();
        }
        try {
            return objectMapper.readValue(json, DayPlan.class);
        } catch (IOException e) {
            throw new RuntimeException("Failed to deserialize DayPlan", e);
        }
    }

    public static WorkingPlan generateDefaultWorkingPlan() {
        WorkingPlan wp = new WorkingPlan();
        LocalTime defaultStartHour = LocalTime.parse("06:00");
        LocalTime defaultEndHour = LocalTime.parse("18:00");
        TimePeroid defaultWorkingPeroid = new TimePeroid(defaultStartHour, defaultEndHour);
        DayPlan defaultDayPlan = new DayPlan();
        defaultDayPlan.setWorkingHours(defaultWorkingPeroid);
        wp.setMonday(defaultDayPlan);
        wp.setTuesday(defaultDayPlan);
        wp.setWednesday(defaultDayPlan);
        wp.setThursday(defaultDayPlan);
        wp.setFriday(defaultDayPlan);
        wp.setSaturday(defaultDayPlan);
        wp.setSunday(defaultDayPlan);
        return wp;
    }
}