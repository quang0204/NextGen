package com.wedbackendservice.nextgen.module.payment.entity;

import com.wedbackendservice.nextgen.module.order.entity.Order;
import jakarta.persistence.*;
import java.math.BigDecimal;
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
@Table(
    name = "payments",
    uniqueConstraints = {
      @UniqueConstraint(name = "uk_payments_transaction_ref", columnNames = "transaction_ref")
    })
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Payment {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long paymentId;

  @ManyToOne(fetch = FetchType.LAZY)
  Order order;

  String paymentMethod;
  String paymentProvider;
  BigDecimal amount;

  @Column(unique = true)
  String transactionRef;
  String status;
  LocalDateTime paidAt;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
