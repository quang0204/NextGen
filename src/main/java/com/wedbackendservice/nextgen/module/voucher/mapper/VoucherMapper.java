package com.wedbackendservice.nextgen.module.voucher.mapper;

import com.wedbackendservice.nextgen.core.util.DateTimeUtil;
import com.wedbackendservice.nextgen.module.voucher.dto.client.response.ValidVoucherResponse;
import com.wedbackendservice.nextgen.module.voucher.dto.portal.response.AdminVoucherItemResponse;
import com.wedbackendservice.nextgen.module.voucher.dto.portal.response.CreateVoucherResponse;
import com.wedbackendservice.nextgen.module.voucher.entity.Voucher;
import java.time.LocalDateTime;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.util.StringUtils;

@Mapper(
    componentModel = "spring",
    imports = {DateTimeUtil.class, LocalDateTime.class})
public interface VoucherMapper {

  @Mapping(target = "code", expression = "java(v.getCode())")
  @Mapping(target = "discountType", expression = "java(normalizeDiscountType(v.getDiscountType()))")
  @Mapping(target = "maxDiscount", expression = "java(v.getMaxDiscount())")
  @Mapping(target = "usedCount", expression = "java(resolveUsedCount(v))")
  @Mapping(target = "remainingCount", expression = "java(resolveRemainingCount(v))")
  @Mapping(target = "startAt", expression = "java(DateTimeUtil.formatIsoInstant(v.getStartDate()))")
  @Mapping(target = "expiredAt", expression = "java(DateTimeUtil.formatIsoInstant(v.getEndDate()))")
  ValidVoucherResponse toValidVoucherResponse(Voucher v);

  @Mapping(target = "code", expression = "java(v.getCode())")
  @Mapping(target = "discountType", expression = "java(normalizeDiscountType(v.getDiscountType()))")
  @Mapping(target = "maxDiscount", expression = "java(v.getMaxDiscount())")
  @Mapping(target = "usedCount", expression = "java(resolveUsedCount(v))")
  @Mapping(target = "startAt", expression = "java(DateTimeUtil.formatIsoInstant(v.getStartDate()))")
  @Mapping(target = "expiredAt", expression = "java(DateTimeUtil.formatIsoInstant(v.getEndDate()))")
  AdminVoucherItemResponse toAdminVoucherItem(Voucher v);

  @Mapping(target = "code", expression = "java(v.getCode())")
  @Mapping(target = "maxDiscount", expression = "java(v.getMaxDiscount())")
  @Mapping(target = "startAt", expression = "java(DateTimeUtil.formatIsoInstant(v.getStartDate()))")
  @Mapping(target = "expiredAt", expression = "java(DateTimeUtil.formatIsoInstant(v.getEndDate()))")
  @Mapping(
      target = "createdAt",
      expression =
          "java(DateTimeUtil.formatIsoInstant(v.getCreatedAt() != null ? v.getCreatedAt() : LocalDateTime.now()))")
  CreateVoucherResponse toCreateVoucherResponse(Voucher v);

  default int resolveUsedCount(Voucher v) {
    return v.getUsedCount() != null ? v.getUsedCount() : 0;
  }

  default Integer resolveRemainingCount(Voucher v) {
    return v.getUsageLimit() != null ? Math.max(0, v.getUsageLimit() - resolveUsedCount(v)) : null;
  }

  @Named("normalizeDiscountType")
  default String normalizeDiscountType(String rawType) {
    if (!StringUtils.hasText(rawType)) {
      return "FIXED";
    }
    String upper = rawType.trim().toUpperCase();
    if ("PERCENT".equals(upper) || "PERCENTAGE".equals(upper)) {
      return "PERCENT";
    }
    if ("FIXED".equals(upper) || "FIXED_AMOUNT".equals(upper) || "AMOUNT".equals(upper)) {
      return "FIXED";
    }
    return upper;
  }
}
