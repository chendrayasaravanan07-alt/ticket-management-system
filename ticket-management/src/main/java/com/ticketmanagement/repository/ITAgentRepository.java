package com.ticketmanagement.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.ticketmanagement.entity.ITAgent;
import java.util.Optional;

public interface ITAgentRepository extends JpaRepository<ITAgent, Long> {

    Optional<ITAgent> findByEmail(String email);

}