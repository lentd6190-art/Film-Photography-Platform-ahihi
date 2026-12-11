package com.lentd6190art.fpp.booking.reservation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SessionAdditionalServiceRepository
        extends JpaRepository<SessionAdditionalService, UUID> {

    List<SessionAdditionalService> findAllBySession_IdOrderByCreatedAtAsc(
            UUID sessionId);
}
