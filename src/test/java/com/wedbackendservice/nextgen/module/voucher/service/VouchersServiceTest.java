package com.wedbackendservice.nextgen.module.voucher.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.wedbackendservice.nextgen.core.exception.AppException;
import com.wedbackendservice.nextgen.core.exception.ErrorCode;
import com.wedbackendservice.nextgen.core.security.SecurityHelper;
import com.wedbackendservice.nextgen.module.notification.repository.AuditLogRepository;
import com.wedbackendservice.nextgen.module.order.adapter.out.persistence.VoucherPersistenceAdapter;
import com.wedbackendservice.nextgen.module.user.entity.User;
import com.wedbackendservice.nextgen.module.voucher.dto.client.request.ApplyVoucherRequest;
import com.wedbackendservice.nextgen.module.voucher.dto.client.response.ApplyVoucherResponse;
import com.wedbackendservice.nextgen.module.voucher.dto.portal.request.CreateVoucherRequest;
import com.wedbackendservice.nextgen.module.voucher.entity.Voucher;
import com.wedbackendservice.nextgen.module.voucher.mapper.VoucherMapper;
import com.wedbackendservice.nextgen.module.voucher.repository.VoucherRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mapstruct.factory.Mappers;

@ExtendWith(MockitoExtension.class)
class VouchersServiceTest {

  @Mock private SecurityHelper securityHelper;
  @Mock private VoucherRepository voucherRepository;
  @Mock private AuditLogRepository auditLogRepository;

  @Spy private VoucherMapper voucherMapper = Mappers.getMapper(VoucherMapper.class);

  @InjectMocks private VouchersService vouchersService;
  @InjectMocks private VoucherPersistenceAdapter voucherPersistenceAdapter;

  @BeforeEach
  void setUp() {
    org.mockito.Mockito.lenient()
        .when(securityHelper.getCurrentUser())
        .thenReturn(User.builder().userId(1L).build());
  }

  private Voucher.VoucherBuilder baseVoucher() {
    LocalDateTime now = LocalDateTime.now();
    return Voucher.builder()
        .voucherId(1L)
        .voucherCode("SALE10")
        .discountType("PERCENT")
        .discountValue(BigDecimal.valueOf(10))
        .maxDiscountAmount(BigDecimal.valueOf(100_000))
        .minOrderValue(BigDecimal.valueOf(500_000))
        .usageLimit(10)
        .usedCount(2)
        .isActive(true)
        .startDate(now.minusDays(1))
        .endDate(now.plusDays(1));
  }

  @Test
  void applyVoucher_capsDiscountAtMaxDiscount() {
    Voucher voucher = baseVoucher().build();
    when(voucherRepository.findByVoucherCodeIgnoreCase("SALE10")).thenReturn(Optional.of(voucher));

    ApplyVoucherResponse res =
        vouchersService.applyVoucher(
            ApplyVoucherRequest.builder()
                .code("SALE10")
                .subtotal(BigDecimal.valueOf(2_000_000))
                .build());

    assertThat(res.getDiscountAmount()).isEqualByComparingTo(BigDecimal.valueOf(100_000));
    assertThat(res.getFinalSubtotal()).isEqualByComparingTo(BigDecimal.valueOf(1_900_000));
  }

  @Test
  void applyVoucher_throwsWhenBelowMinOrderValue() {
    Voucher voucher = baseVoucher().build();
    when(voucherRepository.findByVoucherCodeIgnoreCase("SALE10")).thenReturn(Optional.of(voucher));

    assertThatThrownBy(
            () ->
                vouchersService.applyVoucher(
                    ApplyVoucherRequest.builder()
                        .code("SALE10")
                        .subtotal(BigDecimal.valueOf(400_000))
                        .build()))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ERR_VOUCHER_MIN_ORDER);
  }

  @Test
  void applyVoucher_throwsWhenUsageLimitReached() {
    Voucher voucher = baseVoucher().usageLimit(5).usedCount(5).build();
    when(voucherRepository.findByVoucherCodeIgnoreCase("SALE10")).thenReturn(Optional.of(voucher));

    assertThatThrownBy(
            () ->
                vouchersService.applyVoucher(
                    ApplyVoucherRequest.builder()
                        .code("SALE10")
                        .subtotal(BigDecimal.valueOf(1_000_000))
                        .build()))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ERR_VOUCHER_LIMIT_REACHED);
  }

  @Test
  void applyVoucher_throwsWhenInactive() {
    Voucher voucher = baseVoucher().isActive(false).build();
    when(voucherRepository.findByVoucherCodeIgnoreCase("SALE10")).thenReturn(Optional.of(voucher));

    assertThatThrownBy(
            () ->
                vouchersService.applyVoucher(
                    ApplyVoucherRequest.builder()
                        .code("SALE10")
                        .subtotal(BigDecimal.valueOf(1_000_000))
                        .build()))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ERR_VOUCHER_EXPIRED);
  }

  @Test
  void applyVoucherAndAdapter_rejectExactEndDateBoundary() {
    LocalDateTime exactEnd = LocalDateTime.now().minusNanos(1);
    Voucher expiredAtBoundary = baseVoucher().endDate(exactEnd).build();
    when(voucherRepository.findByVoucherCodeIgnoreCase("SALE10"))
        .thenReturn(Optional.of(expiredAtBoundary));

    assertThatThrownBy(
            () ->
                vouchersService.applyVoucher(
                    ApplyVoucherRequest.builder()
                        .code("SALE10")
                        .subtotal(BigDecimal.valueOf(1_000_000))
                        .build()))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ERR_VOUCHER_EXPIRED);

    LocalDateTime fixedNow = LocalDateTime.of(2026, 12, 2, 12, 0, 0);
    Voucher exactNowVoucher = baseVoucher().endDate(fixedNow).build();
    when(voucherRepository.findByVoucherCodeIgnoreCase("SALE10"))
        .thenReturn(Optional.of(exactNowVoucher));

    assertThatThrownBy(
            () ->
                voucherPersistenceAdapter.applyVoucherAtomic(
                    "SALE10", BigDecimal.valueOf(1_000_000), fixedNow))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.ERR_VOUCHER_EXPIRED);
  }

  @Test
  void getValidVouchers_mapsVoucherNameFromEntity() {
    Voucher voucher = baseVoucher().voucherName("Ưu đãi iPhone 16").build();
    when(voucherRepository.findValidVouchers(org.mockito.ArgumentMatchers.any()))
        .thenReturn(java.util.List.of(voucher));

    var list = vouchersService.getValidVouchers(null);
    assertThat(list).hasSize(1);
    assertThat(list.get(0).getVoucherName()).isEqualTo("Ưu đãi iPhone 16");
    assertThat(list.get(0).getCode()).isEqualTo("SALE10");
  }

  @Test
  void createVoucher_rejectsPastDatesAndNonPositiveOrNegativeAmounts() {
    when(securityHelper.authenticateAdmin())
        .thenReturn(User.builder().userId(1L).fullName("Admin").build());
    when(voucherRepository.existsByVoucherCodeIgnoreCase(org.mockito.ArgumentMatchers.anyString()))
        .thenReturn(false);

    CreateVoucherRequest pastDateReq =
        CreateVoucherRequest.builder()
            .code("PAST10")
            .discountType("FIXED")
            .discountValue(BigDecimal.valueOf(50_000))
            .usageLimit(10)
            .startAt(LocalDateTime.now().minusDays(2).toString())
            .expiredAt(LocalDateTime.now().minusDays(1).toString())
            .build();

    assertThatThrownBy(() -> vouchersService.createVoucher(pastDateReq))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REQUEST);

    CreateVoucherRequest zeroFixedReq =
        CreateVoucherRequest.builder()
            .code("ZERO10")
            .discountType("FIXED")
            .discountValue(BigDecimal.ZERO)
            .usageLimit(10)
            .startAt(LocalDateTime.now().plusHours(1).toString())
            .expiredAt(LocalDateTime.now().plusDays(1).toString())
            .build();

    assertThatThrownBy(() -> vouchersService.createVoucher(zeroFixedReq))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REQUEST);

    CreateVoucherRequest negativeMinOrderReq =
        CreateVoucherRequest.builder()
            .code("NEGMIN10")
            .discountType("FIXED")
            .discountValue(BigDecimal.valueOf(50_000))
            .minOrderValue(BigDecimal.valueOf(-10_000))
            .usageLimit(10)
            .startAt(LocalDateTime.now().plusHours(1).toString())
            .expiredAt(LocalDateTime.now().plusDays(1).toString())
            .build();

    assertThatThrownBy(() -> vouchersService.createVoucher(negativeMinOrderReq))
        .isInstanceOf(AppException.class)
        .hasFieldOrPropertyWithValue("errorCode", ErrorCode.INVALID_REQUEST);
  }
}
