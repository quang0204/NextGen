package com.wedbackendservice.nextgen.module.voucher.mapper;

import com.wedbackendservice.nextgen.core.util.DateTimeUtil;
import com.wedbackendservice.nextgen.module.product.entity.ProductVariant;
import com.wedbackendservice.nextgen.module.user.entity.User;
import com.wedbackendservice.nextgen.module.voucher.dto.client.response.ActivePromotionResponse;
import com.wedbackendservice.nextgen.module.voucher.dto.client.response.ActivePromotionVariantResponse;
import com.wedbackendservice.nextgen.module.voucher.dto.portal.response.AdminPromotionItemResponse;
import com.wedbackendservice.nextgen.module.voucher.dto.portal.response.CreatePromotionResponse;
import com.wedbackendservice.nextgen.module.voucher.entity.Promotion;
import com.wedbackendservice.nextgen.module.voucher.entity.PromotionVariant;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(
    componentModel = "spring",
    imports = {DateTimeUtil.class, LocalDateTime.class})
public interface PromotionMapper {

  @Mapping(source = "pv.promoVariantId", target = "promoVariantId")
  @Mapping(source = "pv.variant.variantId", target = "variantId")
  @Mapping(source = "pv.variant.product.productId", target = "productId")
  @Mapping(source = "pv.variant.product.productName", target = "productName")
  @Mapping(source = "pv.variant.sku", target = "sku")
  @Mapping(source = "pv.variant.color", target = "color")
  @Mapping(source = "pv.variant.romGb", target = "romGb")
  @Mapping(target = "listPrice", expression = "java(resolveListPrice(pv.getVariant()))")
  @Mapping(target = "promoPrice", expression = "java(resolvePromoPrice(pv))")
  @Mapping(target = "discountPercent", expression = "java(resolveDiscountPercent(pv))")
  @Mapping(source = "availableQty", target = "availableQty")
  ActivePromotionVariantResponse toActivePromotionVariant(PromotionVariant pv, int availableQty);

  @Mapping(source = "p.promotionId", target = "promotionId")
  @Mapping(target = "name", expression = "java(p.getName())")
  @Mapping(source = "p.description", target = "description")
  @Mapping(target = "startAt", expression = "java(DateTimeUtil.formatIsoInstant(p.getStartDate()))")
  @Mapping(target = "endAt", expression = "java(DateTimeUtil.formatIsoInstant(p.getEndDate()))")
  @Mapping(target = "status", expression = "java(p.resolveStatus(now))")
  @Mapping(source = "variants", target = "variants")
  ActivePromotionResponse toActivePromotionResponse(
      Promotion p, List<ActivePromotionVariantResponse> variants, LocalDateTime now);

  @Mapping(source = "p.promotionId", target = "promotionId")
  @Mapping(target = "name", expression = "java(p.getName())")
  @Mapping(source = "p.description", target = "description")
  @Mapping(target = "startAt", expression = "java(DateTimeUtil.formatIsoInstant(p.getStartDate()))")
  @Mapping(target = "endAt", expression = "java(DateTimeUtil.formatIsoInstant(p.getEndDate()))")
  @Mapping(target = "status", expression = "java(p.resolveStatus(now))")
  @Mapping(
      target = "appliedVariantsCount",
      expression = "java(variants != null ? variants.size() : 0)")
  @Mapping(target = "createdBy", expression = "java(formatCreatedBy(p.getCreatedBy()))")
  @Mapping(target = "createdAt", expression = "java(DateTimeUtil.formatIsoInstant(p.getCreatedAt()))")
  @Mapping(source = "variants", target = "variants")
  AdminPromotionItemResponse toAdminPromotionItem(
      Promotion p, List<ActivePromotionVariantResponse> variants, LocalDateTime now);

  @Mapping(source = "p.promotionId", target = "promotionId")
  @Mapping(target = "name", expression = "java(p.getName())")
  @Mapping(source = "appliedVariantsCount", target = "appliedVariantsCount")
  @Mapping(source = "p.status", target = "status")
  @Mapping(target = "startAt", expression = "java(DateTimeUtil.formatIsoInstant(p.getStartDate()))")
  @Mapping(target = "endAt", expression = "java(DateTimeUtil.formatIsoInstant(p.getEndDate()))")
  @Mapping(
      target = "createdAt",
      expression =
          "java(DateTimeUtil.formatIsoInstant(p.getCreatedAt() != null ? p.getCreatedAt() : LocalDateTime.now()))")
  CreatePromotionResponse toCreatePromotionResponse(Promotion p, int appliedVariantsCount);

  default BigDecimal resolveListPrice(ProductVariant v) {
    if (v == null) {
      return BigDecimal.ZERO;
    }
    if (v.getCompareAtPrice() != null && v.getCompareAtPrice().compareTo(BigDecimal.ZERO) > 0) {
      return v.getCompareAtPrice();
    }
    return v.getPrice() != null ? v.getPrice() : BigDecimal.ZERO;
  }

  default BigDecimal resolvePromoPrice(PromotionVariant pv) {
    BigDecimal listPrice = resolveListPrice(pv.getVariant());
    return pv.getPromoPrice() != null ? pv.getPromoPrice() : listPrice;
  }

  default int resolveDiscountPercent(PromotionVariant pv) {
    BigDecimal listPrice = resolveListPrice(pv.getVariant());
    BigDecimal promoPrice = resolvePromoPrice(pv);
    if (listPrice.compareTo(BigDecimal.ZERO) > 0 && promoPrice.compareTo(listPrice) < 0) {
      return listPrice
          .subtract(promoPrice)
          .multiply(BigDecimal.valueOf(100))
          .divide(listPrice, 0, RoundingMode.HALF_UP)
          .intValue();
    }
    return 0;
  }

  default String formatCreatedBy(User createdBy) {
    if (createdBy == null || createdBy.getFullName() == null) {
      return "Admin";
    }
    String roleName = createdBy.getRole() != null ? createdBy.getRole().name() : "Admin";
    return createdBy.getFullName() + " (" + roleName + ")";
  }
}
