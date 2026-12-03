package com.wedbackendservice.nextgen.module.notification.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
    name = "inbox_events",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_inbox_event_consumer",
          columnNames = {"event_id", "consumer_group"})
    },
    indexes = {@Index(name = "idx_inbox_event_id", columnList = "event_id")})
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class InboxEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @Column(nullable = false)
  String eventId;

  @Column(nullable = false)
  String consumerGroup;

  String eventType;

  String aggregateId;

  @CreatedDate LocalDateTime processedAt;
}
