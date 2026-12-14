package com.ticketmanagement.service;

import org.springframework.stereotype.Service;
import com.ticketmanagement.entity.User;
import com.ticketmanagement.repository.UserRepository;
import com.ticketmanagement.enums.Role;

import com.ticketmanagement.entity.ITAgent;
import com.ticketmanagement.repository.ITAgentRepository;

import java.util.List;

@Service
public class ITAgentService {

    private final ITAgentRepository itAgentRepository;
    private final UserRepository userRepository;

    public ITAgentService(
            ITAgentRepository itAgentRepository,
            UserRepository userRepository) {
        this.itAgentRepository = itAgentRepository;
        this.userRepository = userRepository;
    }

    public ITAgent createAgent(ITAgent agent) {

        User user = userRepository.findByEmail(agent.getEmail())
                .orElseThrow(() -> new RuntimeException("User account not found"));

        if (user.getRole() != Role.AGENT) {
            throw new RuntimeException(
                    "Only users with AGENT role can be registered as IT agents");
        }

        agent.setName(user.getName());

        return itAgentRepository.save(agent);
    }

    public List<ITAgent> getAllAgents() {

        return itAgentRepository.findAll().stream()
                .filter(agent -> {
                    return userRepository.findByEmail(agent.getEmail())
                            .map(user -> user.getRole() == Role.AGENT)
                            .orElse(false);
                })
                .map(agent -> {
                    User user = userRepository.findByEmail(agent.getEmail())
                            .orElseThrow();

                    agent.setName(user.getName());
                    return agent;
                })
                .toList();
    }

    public ITAgent getAgentById(Long id) {
        return itAgentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "IT Agent not found with ID: " + id));
    }

}
