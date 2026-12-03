package com.wedbackendservice.nextgen.module.voucher.entity;

import com.wedbackendservice.nextgen.module.product.entity.ProductVariant;
import jakarta.persistence.*;
import java.math.BigDecimal;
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
    name = "promotion_variants",
    uniqueConstraints = {
      @UniqueConstraint(
          name = "uk_promotion_variants_promo_variant",
          columnNames = {"promotion_promotion_id", "variant_variant_id"})
    })
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromotionVariant {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long promoVariantId;

  @ManyToOne(fetch = FetchType.LAZY)
  Promotion promotion;

  @ManyToOne(fetch = FetchType.LAZY)
  ProductVariant variant;

  BigDecimal promotionalPrice;
  @CreatedDate LocalDateTime createdAt;

  public BigDecimal getPromoPrice() {
    return promotionalPrice;
  }

  public void setPromoPrice(BigDecimal promoPrice) {
    this.promotionalPrice = promoPrice;
  }
}
