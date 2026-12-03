package com.wedbackendservice.nextgen.module.product.entity;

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
    name = "products",
    uniqueConstraints = {@UniqueConstraint(name = "uk_products_slug", columnNames = "slug")})
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Product {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long productId;

  @ManyToOne(fetch = FetchType.LAZY)
  Category category;

  @ManyToOne(fetch = FetchType.LAZY)
  Brand brand;

  String productName;

  @Column(unique = true)
  String slug;

  @Column(columnDefinition = "TEXT")
  String description;
  BigDecimal basePrice;

  @Column(length = 1000)
  String thumbnailUrl;

  String status;

  @Column(name = "warranty_policy", columnDefinition = "TEXT")
  String warrantyPolicy;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
