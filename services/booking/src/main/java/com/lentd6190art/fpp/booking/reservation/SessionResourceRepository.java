package com.lentd6190art.fpp.booking.reservation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessionResourceRepository
                extends JpaRepository<SessionResource, UUID> {

        List<SessionResource> findAllBySession_IdOrderByCreatedAtAsc(
                        UUID sessionId);

        Optional<SessionResource> findByIdAndSession_Id(
                        UUID id,
                        UUID sessionId);
}