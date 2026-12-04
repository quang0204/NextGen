package com.wedbackendservice.nextgen.module.voucher.controller.portal;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.wedbackendservice.nextgen.core.exception.GlobalExceptionHandler;
import com.wedbackendservice.nextgen.module.inventory.controller.portal.AdminInventoriesController;
import com.wedbackendservice.nextgen.module.inventory.service.portal.InventoriesService;
import com.wedbackendservice.nextgen.module.voucher.service.PromotionsService;
import com.wedbackendservice.nextgen.module.voucher.service.VouchersService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@ExtendWith(MockitoExtension.class)
class AdminValidationControllerTest {

  @Mock private PromotionsService promotionsService;
  @Mock private VouchersService vouchersService;
  @Mock private InventoriesService inventoriesService;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
    validator.afterPropertiesSet();
    mockMvc =
        MockMvcBuilders.standaloneSetup(
                new AdminPromotionsController(promotionsService),
                new AdminVouchersController(vouchersService),
                new AdminInventoriesController(inventoriesService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .setValidator(validator)
            .build();
  }

  @Test
  void createPromotion_rejectsNegativeAndZeroPromoPriceAtDtoValidation() throws Exception {
    for (String badPrice : new String[] {"-10000", "0"}) {
      String payload =
          """
          {
            "name": "Flash Sale Bad",
            "startAt": "2030-01-01T10:00:00Z",
            "endAt": "2030-01-02T10:00:00Z",
            "variants": [{ "variantId": 1, "promoPrice": %s }]
          }
          """
              .formatted(badPrice);

      mockMvc
          .perform(
              post("/api/v1/admin/promotions")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content(payload))
          .andExpect(status().isBadRequest())
          .andExpect(jsonPath("$.success").value(false))
          .andExpect(jsonPath("$.error").value("INVALID_REQUEST"));
    }

    verifyNoInteractions(promotionsService);
  }

  @Test
  void createVoucher_rejectsNegativeMinOrderAndMaxDiscountAtDtoValidation() throws Exception {
    String negativeMinOrderPayload =
        """
        {
          "code": "BADMIN",
          "discountType": "FIXED",
          "discountValue": 50000,
          "minOrderValue": -1,
          "usageLimit": 10,
          "startAt": "2030-01-01T10:00:00Z",
          "expiredAt": "2030-01-02T10:00:00Z"
        }
        """;

    mockMvc
        .perform(
            post("/api/v1/admin/vouchers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(negativeMinOrderPayload))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("INVALID_REQUEST"));

    String negativeMaxDiscountPayload =
        """
        {
          "code": "BADMAX",
          "discountType": "PERCENT",
          "discountValue": 10,
          "maxDiscount": -5000,
          "usageLimit": 10,
          "startAt": "2030-01-01T10:00:00Z",
          "expiredAt": "2030-01-02T10:00:00Z"
        }
        """;

    mockMvc
        .perform(
            post("/api/v1/admin/vouchers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(negativeMaxDiscountPayload))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("INVALID_REQUEST"));

    verifyNoInteractions(vouchersService);
  }

  @Test
  void adjustInventory_rejectsNegativeActualCountAtDtoValidation() throws Exception {
    String payload =
        """
        {
          "variantId": 100,
          "actualCount": -5,
          "reason": "Kiểm kê âm"
        }
        """;

    mockMvc
        .perform(
            post("/api/v1/admin/inventories/adjustments")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.success").value(false))
        .andExpect(jsonPath("$.error").value("INVALID_REQUEST"));

    verifyNoInteractions(inventoriesService);
  }
}
