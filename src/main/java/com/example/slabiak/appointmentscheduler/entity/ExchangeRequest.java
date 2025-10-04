package com.example.slabiak.appointmentscheduler.entity;

import org.springframework.data.annotation.Transient;
import org.springframework.data.relational.core.mapping.Table;

@Table("exchanges")
public class ExchangeRequest extends BaseEntity {

    private ExchangeStatus status;
    private int requestorId;
    @Transient
    private Appointment requestor;
    private int requestedId;
    @Transient
    private Appointment requested;

    public ExchangeRequest() {
    }

    public ExchangeRequest(int requestorId, int requestedId, ExchangeStatus status) {
        this.status = status;
        this.requestorId = requestorId;
        this.requestedId = requestedId;
    }

    public ExchangeStatus getStatus() {
        return status;
    }

    public void setStatus(ExchangeStatus status) {
        this.status = status;
    }

    public Appointment getRequestor() {
        return requestor;
    }

    public void setRequestor(Appointment requestor) {
        this.requestor = requestor;
        if (requestor != null) {
            this.requestorId = requestor.getId();
        }
    }

    public Appointment getRequested() {
        return requested;
    }

    public void setRequested(Appointment requested) {
        this.requested = requested;
        if (requested != null) {
            this.requestedId = requested.getId();
        }
    }

    public int getRequestorId() {
        return requestorId;
    }

    public void setRequestorId(int requestorId) {
        this.requestorId = requestorId;
    }

    public int getRequestedId() {
        return requestedId;
    }

    public void setRequestedId(int requestedId) {
        this.requestedId = requestedId;
    }
}
