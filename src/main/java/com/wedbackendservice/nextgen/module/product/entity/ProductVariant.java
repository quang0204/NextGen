package com.wedbackendservice.nextgen.module.product.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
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
    name = "product_variants",
    uniqueConstraints = {@UniqueConstraint(name = "uk_product_variants_sku", columnNames = "sku")})
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class ProductVariant {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long variantId;

  @ManyToOne(fetch = FetchType.LAZY)
  Product product;

  @Column(unique = true)
  String sku;
  String variantName;
  BigDecimal price;
  BigDecimal compareAtPrice;
  String color;
  Integer ramGb;
  Integer romGb;

  @Column(name = "connection_type")
  String connectionType;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "attributes", columnDefinition = "json")
  Map<String, Object> attributes;

  @Column(length = 1000)
  String imageUrl;

  String status;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
