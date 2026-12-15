package com.smartdesk.ticket.service;

import java.util.List;

import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.smartdesk.ticket.dto.CreateTicketRequest;
import com.smartdesk.ticket.dto.TicketResponse;
import com.smartdesk.ticket.entity.Ticket;
import com.smartdesk.ticket.entity.TicketStatus;
import com.smartdesk.ticket.exception.TicketNotFoundException;
import com.smartdesk.ticket.repository.TicketRepository;

@Service
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository repository;

    public TicketService(TicketRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TicketResponse create(CreateTicketRequest request) {
        Ticket ticket = new Ticket(request.title(), request.description(), request.priority());
        return TicketResponse.from(repository.saveAndFlush(ticket));
    }
    
    @Cacheable(value="tickets", key ="#id")
    public TicketResponse get(Long id) {
        return TicketResponse.from(find(id));
    }

    public List<TicketResponse> list() {
        return repository.findAll(Sort.by("id")).stream().map(TicketResponse::from).toList();
    }

    @Transactional
    @CachePut(value = "tickets", key ="#id")
    public TicketResponse updateStatus(Long id, TicketStatus status) {
        Ticket ticket = find(id);
        ticket.changeStatus(status);
        return TicketResponse.from(repository.saveAndFlush(ticket));
    }

    private Ticket find(Long id) {
        return repository.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
    }
}
