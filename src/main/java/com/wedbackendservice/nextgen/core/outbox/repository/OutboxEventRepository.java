package com.wedbackendservice.nextgen.core.outbox.repository;

import com.wedbackendservice.nextgen.core.outbox.entity.OutboxEvent;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
  List<OutboxEvent> findByStatusOrderByCreatedAtAsc(String status, Pageable pageable);

  @Modifying(flushAutomatically = true)
  @Query(
      "UPDATE OutboxEvent e SET e.status = 'PROCESSING', e.claimedAt = :now WHERE e.id = :id AND e.status = 'PENDING'")
  int claimEventAtomic(@Param("id") Long id, @Param("now") LocalDateTime now);

  @Modifying(flushAutomatically = true)
  @Query(
      "UPDATE OutboxEvent e SET e.status = 'PENDING', e.claimedAt = NULL "
          + "WHERE e.status = 'PROCESSING' AND COALESCE(e.claimedAt, e.createdAt) <= :staleBefore")
  int releaseStaleProcessing(@Param("staleBefore") LocalDateTime staleBefore);
}
