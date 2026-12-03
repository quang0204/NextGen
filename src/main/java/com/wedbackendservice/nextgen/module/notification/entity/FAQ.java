package com.wedbackendservice.nextgen.module.notification.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "faqs")
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FAQ {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long faqId;

  @Column(columnDefinition = "TEXT")
  String question;

  @Column(columnDefinition = "TEXT")
  String answer;
  String category;
  Integer displayOrder;

  @Builder.Default Boolean isActive = true;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
