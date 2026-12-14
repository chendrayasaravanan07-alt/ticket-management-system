package com.ticketmanagement.entity;

import com.ticketmanagement.enums.TicketStatus;

import jakarta.validation.constraints.NotNull;

public class UpdateStatusRequest {
    @NotNull(message ="Ticket status is required")
    private TicketStatus status;

    public TicketStatus getStatus(){
        return status;
    }

    public void setStatus(TicketStatus status){
        this.status=status;
    }
}
