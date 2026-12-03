package com.wedbackendservice.nextgen.module.cart.entity;

import com.wedbackendservice.nextgen.module.product.entity.ProductVariant;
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
    name = "cart_items",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_cart_items_cart_variant",
          columnNames = {"cart_cart_id", "variant_variant_id"})
    })
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class CartItem {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long cartItemId;

  @ManyToOne(fetch = FetchType.LAZY)
  Cart cart;

  @ManyToOne(fetch = FetchType.LAZY)
  ProductVariant variant;

  Integer quantity;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
