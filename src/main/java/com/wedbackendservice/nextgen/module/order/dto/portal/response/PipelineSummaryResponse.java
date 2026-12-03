package com.wedbackendservice.nextgen.module.order.dto.portal.response;

import java.math.BigDecimal;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PipelineSummaryResponse {
  Long pending;
  Long pendingPayment;
  Long waitingConfirmation;
  Long confirmed;
  Long preparing;
  Long pickedUp;
  Long shipping;
  Long delivered;
  Long returning;
  Long completed;
  Long cancelled;
  Long totalOrders;
  BigDecimal completedRevenue;
}
