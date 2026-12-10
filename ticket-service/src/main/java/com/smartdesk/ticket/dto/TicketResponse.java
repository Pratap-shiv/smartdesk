package com.smartdesk.ticket.dto;

import java.io.Serializable;
import java.time.Instant;

import com.smartdesk.ticket.entity.Ticket;
import com.smartdesk.ticket.entity.TicketPriority;
import com.smartdesk.ticket.entity.TicketStatus;

public record TicketResponse (
        Long id,
        String title,
        String description,
        TicketStatus status,
        TicketPriority priority,
        Instant createdAt,
        Instant updatedAt) implements Serializable {

    public static TicketResponse from(Ticket t) {
        return new TicketResponse(t.getId(), t.getTitle(), t.getDescription(),t.getStatus(), t.getPriority(), t.getCreatedAt(), t.getUpdatedAt());
    }
}
