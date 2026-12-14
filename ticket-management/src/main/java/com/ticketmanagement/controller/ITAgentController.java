package com.ticketmanagement.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.ticketmanagement.entity.ITAgent;
import com.ticketmanagement.service.ITAgentService;

import jakarta.validation.Valid;
import java.util.*;

@RestController
@RequestMapping("/api/agents")
public class ITAgentController {

    private final ITAgentService itAgentService;

    public ITAgentController(ITAgentService itAgentService) {
        this.itAgentService = itAgentService;
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<ITAgent> createAgent(
            @Valid @RequestBody ITAgent agent) {

        ITAgent createdAgent = itAgentService.createAgent(agent);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(createdAgent);
    }

    @GetMapping
    public ResponseEntity<List<ITAgent>> getAllAgents() {
        return ResponseEntity.ok(itAgentService.getAllAgents());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ITAgent> getAgentById(@PathVariable Long id) {
        return ResponseEntity.ok(itAgentService.getAgentById(id));
    }
}