package com.wedbackendservice.nextgen.db;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.wedbackendservice.nextgen.core.outbox.entity.OutboxEvent;
import com.wedbackendservice.nextgen.core.outbox.repository.OutboxEventRepository;
import com.wedbackendservice.nextgen.module.notification.entity.AuditLog;
import com.wedbackendservice.nextgen.module.notification.entity.InboxEvent;
import com.wedbackendservice.nextgen.module.notification.entity.Notification;
import com.wedbackendservice.nextgen.module.notification.repository.AuditLogRepository;
import com.wedbackendservice.nextgen.module.notification.repository.InboxEventRepository;
import com.wedbackendservice.nextgen.module.notification.repository.NotificationRepository;
import com.wedbackendservice.nextgen.module.order.entity.Order;
import com.wedbackendservice.nextgen.module.order.repository.OrderRepository;
import com.wedbackendservice.nextgen.module.user.entity.User;
import com.wedbackendservice.nextgen.module.user.enums.Role;
import com.wedbackendservice.nextgen.module.user.enums.UserStatus;
import com.wedbackendservice.nextgen.module.user.repository.UserRepository;
import com.wedbackendservice.nextgen.module.voucher.entity.Voucher;
import com.wedbackendservice.nextgen.module.voucher.repository.VoucherRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class SchemaAndLiquibaseDataJpaTest {

  @Autowired private InboxEventRepository inboxEventRepository;
  @Autowired private NotificationRepository notificationRepository;
  @Autowired private AuditLogRepository auditLogRepository;
  @Autowired private OutboxEventRepository outboxEventRepository;
  @Autowired private VoucherRepository voucherRepository;
  @Autowired private OrderRepository orderRepository;
  @Autowired private UserRepository userRepository;
  @Autowired private EntityManager entityManager;

  @Test
  void contextLoadsWithLiquibaseAndHibernateValidate() {
    LocalDateTime claimedAt = LocalDateTime.now();
    OutboxEvent saved =
        outboxEventRepository.saveAndFlush(
            OutboxEvent.builder()
                .aggregateType("Order")
                .aggregateId("1001")
                .eventType("ORDER_CREATED")
                .topic("order-events")
                .payload("{\"orderId\":1001}")
                .status("PROCESSING")
                .retryCount(0)
                .claimedAt(claimedAt)
                .build());

    assertThat(saved.getId()).isNotNull();
    assertThat(saved.getClaimedAt()).isEqualTo(claimedAt);
  }

  @Test
  void duplicateInboxEventForSameConsumerGroupThrowsDataIntegrityViolation() {
    inboxEventRepository.saveAndFlush(
        InboxEvent.builder()
            .eventId("evt-duplicate-1")
            .consumerGroup("nextgen-order-saga-group")
            .eventType("ORDER_CREATED")
            .aggregateId("1001")
            .build());

    assertThatThrownBy(
            () ->
                inboxEventRepository.saveAndFlush(
                    InboxEvent.builder()
                        .eventId("evt-duplicate-1")
                        .consumerGroup("nextgen-order-saga-group")
                        .eventType("ORDER_CREATED")
                        .aggregateId("1001")
                        .build()))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void longTextColumnsAcceptPayloadsOver500Characters() {
    String longText = "A".repeat(1200);

    Notification notification =
        notificationRepository.saveAndFlush(
            Notification.builder().title("Long notification").content(longText).build());
    AuditLog auditLog =
        auditLogRepository.saveAndFlush(
            AuditLog.builder()
                .action("UPDATE")
                .entityName("Order")
                .entityId(1L)
                .oldValue(longText)
                .newValue(longText)
                .build());

    assertThat(notification.getContent()).hasSize(1200);
    assertThat(auditLog.getOldValue()).hasSize(1200);
    assertThat(auditLog.getNewValue()).hasSize(1200);
  }

  @Test
  void decrementUsedCountAtomicDoesNotDetachManagedOrderOrLazyUser() {
    User user =
        userRepository.saveAndFlush(
            User.builder()
                .email("detach-check@nextgen.vn")
                .fullName("Detach Check")
                .role(Role.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .build());
    Voucher voucher =
        voucherRepository.saveAndFlush(
            Voucher.builder()
                .voucherCode("DETACH10")
                .voucherName("Detach Test")
                .discountType("FIXED")
                .discountValue(BigDecimal.valueOf(10000))
                .usageLimit(10)
                .usedCount(1)
                .isActive(true)
                .build());
    Order order =
        orderRepository.saveAndFlush(
            Order.builder()
                .orderCode("DH-DETACH-1")
                .user(user)
                .voucher(voucher)
                .status("PENDING_PAYMENT")
                .paymentMethod("BANK_TRANSFER")
                .paymentStatus("UNPAID")
                .totalAmount(BigDecimal.valueOf(100000))
                .finalAmount(BigDecimal.valueOf(90000))
                .build());

    entityManager.clear();

    Order managedOrder = orderRepository.findById(order.getOrderId()).orElseThrow();
    int updated = voucherRepository.decrementUsedCountAtomic(voucher.getVoucherId());

    assertThat(updated).isEqualTo(1);
    assertThat(entityManager.contains(managedOrder)).isTrue();
    assertThat(managedOrder.getUser().getEmail()).isEqualTo("detach-check@nextgen.vn");
  }
}
