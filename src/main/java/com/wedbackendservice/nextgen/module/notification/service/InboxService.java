package com.wedbackendservice.nextgen.module.notification.service;

import com.wedbackendservice.nextgen.module.notification.entity.InboxEvent;
import com.wedbackendservice.nextgen.module.notification.repository.InboxEventRepository;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class InboxService {

  private final InboxEventRepository inboxEventRepository;

  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public boolean claimEvent(
      String eventId, String consumerGroup, String eventType, String aggregateId) {
    if (eventId == null || eventId.isBlank()) {
      return true;
    }
    try {
      inboxEventRepository.saveAndFlush(
          InboxEvent.builder()
              .eventId(eventId)
              .consumerGroup(consumerGroup)
              .eventType(eventType)
              .aggregateId(aggregateId)
              .processedAt(LocalDateTime.now())
              .build());
      return true;
    } catch (DataIntegrityViolationException e) {
      log.debug(
          "[InboxService] Event {} already claimed in inbox for consumer {}",
          eventId,
          consumerGroup);
      return false;
    }
  }

  @Transactional(readOnly = true)
  public boolean isAlreadyProcessed(String eventId, String consumerGroup) {
    if (eventId == null || eventId.isBlank()) {
      return false;
    }
    return inboxEventRepository.existsByEventIdAndConsumerGroup(eventId, consumerGroup);
  }

  @Transactional
  public void markAsProcessed(
      String eventId, String consumerGroup, String eventType, String aggregateId) {
    if (eventId == null || eventId.isBlank()) {
      return;
    }
    try {
      inboxEventRepository.save(
          InboxEvent.builder()
              .eventId(eventId)
              .consumerGroup(consumerGroup)
              .eventType(eventType)
              .aggregateId(aggregateId)
              .processedAt(LocalDateTime.now())
              .build());
    } catch (Exception e) {
      log.debug(
          "[InboxService] Event {} already recorded in inbox for consumer {}",
          eventId,
          consumerGroup);
    }
  }
}
