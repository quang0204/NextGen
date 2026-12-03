package com.wedbackendservice.nextgen.module.product.entity;

import com.wedbackendservice.nextgen.module.order.entity.OrderItem;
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
@Table(
    name = "reviews",
    uniqueConstraints = {
      @UniqueConstraint(name = "uk_reviews_order_item", columnNames = "order_item_order_item_id")
    })
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Review {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long reviewId;

  @ManyToOne(fetch = FetchType.LAZY)
  OrderItem orderItem;

  @Column(nullable = false)
  Integer rating;

  @Column(columnDefinition = "TEXT")
  String comment;

  Boolean isVerifiedPurchase;

  @Builder.Default String status = "VISIBLE";

  @Column(columnDefinition = "TEXT")
  String reply;
  LocalDateTime repliedAt;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
