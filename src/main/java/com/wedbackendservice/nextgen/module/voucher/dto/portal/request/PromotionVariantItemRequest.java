package com.wedbackendservice.nextgen.module.voucher.dto.portal.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PromotionVariantItemRequest {
  @NotNull(message = "variantId không được để trống")
  Long variantId;

  @NotNull(message = "promoPrice không được để trống")
  @Positive(message = "promoPrice phải lớn hơn 0")
  BigDecimal promoPrice;
}
