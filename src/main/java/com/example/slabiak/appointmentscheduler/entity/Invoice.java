package com.example.slabiak.appointmentscheduler.entity;

import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Table;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.List;

// statuses: issued,paid

@Table("invoices")
public class Invoice extends BaseEntity {

    private String number;
    private String status;
    private double totalAmount;

    @DateTimeFormat(pattern = "MM/dd/yyyy")
    private LocalDateTime issued;

    @Transient
    private List<Appointment> appointments;

    public Invoice() {
    }

    public Invoice(String number, String status, LocalDateTime issued, List<Appointment> appointments) {
        this.number = number;
        this.status = status;
        this.issued = issued;
        this.appointments = appointments;
        if (appointments != null) {
            this.totalAmount = appointments.stream()
                    .mapToDouble(a -> a.getWork().getPrice())
                    .sum();
        }
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getIssued() {
        return issued;
    }

    public void setIssued(LocalDateTime issued) {
        this.issued = issued;
    }

    public String getNumber() {
        return number;
    }

    public void setNumber(String number) {
        this.number = number;
    }

    public double getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(double totalAmount) {
        this.totalAmount = totalAmount;
    }

    public List<Appointment> getAppointments() {
        return appointments;
    }

    public void setAppointments(List<Appointment> appointments) {
        this.appointments = appointments;
    }
}
