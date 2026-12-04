package com.wedbackendservice.nextgen.module.inventory.service.portal;

import com.wedbackendservice.nextgen.core.dto.PageResponse;
import com.wedbackendservice.nextgen.core.exception.AppException;
import com.wedbackendservice.nextgen.core.exception.ErrorCode;
import com.wedbackendservice.nextgen.core.security.SecurityHelper;
import com.wedbackendservice.nextgen.core.util.DateTimeUtil;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.request.InventoryAdjustmentRequest;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.AdminInventoryDetailResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.AdminInventoryListResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.InventoryAdjustmentResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.InventoryItemResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.InventorySummaryResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.InventoryTransactionItemResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.LowStockItemResponse;
import com.wedbackendservice.nextgen.module.inventory.entity.Inventory;
import com.wedbackendservice.nextgen.module.inventory.entity.InventoryTransaction;
import com.wedbackendservice.nextgen.module.inventory.enums.InventoryTransactionType;
import com.wedbackendservice.nextgen.module.inventory.enums.StockStatus;
import com.wedbackendservice.nextgen.module.inventory.mapper.InventoryMapper;
import com.wedbackendservice.nextgen.module.inventory.repository.InventoryRepository;
import com.wedbackendservice.nextgen.module.inventory.repository.InventoryTransactionRepository;
import com.wedbackendservice.nextgen.module.notification.repository.AuditLogRepository;
import com.wedbackendservice.nextgen.module.product.entity.Product;
import com.wedbackendservice.nextgen.module.product.entity.ProductVariant;
import com.wedbackendservice.nextgen.module.product.repository.ProductVariantRepository;
import com.wedbackendservice.nextgen.module.user.entity.User;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoriesService {

  private final SecurityHelper securityHelper;
  private final InventoryRepository inventoryRepository;
  private final InventoryTransactionRepository inventoryTransactionRepository;
  private final ProductVariantRepository productVariantRepository;
  private final AuditLogRepository auditLogRepository;
  private final InventoryMapper inventoryMapper;

  /**
   * API 5.1: [GET] /api/v1/admin/inventories — Bảng theo dõi tồn kho biến thể SKU (STAFF / ADMIN)
   */
  @Transactional(readOnly = true)
  public AdminInventoryListResponse getAdminInventories(
      int page, int size, String keyword, String status, Boolean lowStockOnly) {
    securityHelper.authenticateStaffOrAdmin();

    int safePage = Math.max(page, 1) - 1;
    int safeSize = (size <= 0 || size > 100) ? 10 : size;
    Pageable pageable =
        PageRequest.of(
            safePage,
            safeSize,
            Sort.by(Sort.Direction.DESC, "updatedAt")
                .and(Sort.by(Sort.Direction.DESC, "inventoryId")));

    Specification<Inventory> spec =
        (root, query, cb) -> {
          List<Predicate> predicates = new ArrayList<>();
          Join<Inventory, ProductVariant> variantJoin = root.join("variant", JoinType.LEFT);
          Join<ProductVariant, Product> productJoin = variantJoin.join("product", JoinType.LEFT);

          if (StringUtils.hasText(keyword)) {
            String kw = "%" + keyword.trim().toLowerCase() + "%";
            Predicate skuMatch = cb.like(cb.lower(variantJoin.get("sku")), kw);
            Predicate nameMatch = cb.like(cb.lower(productJoin.get("productName")), kw);
            predicates.add(cb.or(skuMatch, nameMatch));
          }

          var availDiff =
              cb.diff(
                  cb.coalesce(root.get("quantity"), 0),
                  cb.coalesce(root.get("reservedQuantity"), 0));
          var thresholdVal = cb.coalesce(root.get("minThreshold"), 5);

          if (Boolean.TRUE.equals(lowStockOnly)) {
            predicates.add(cb.lessThanOrEqualTo(availDiff, thresholdVal));
          }

          if (StringUtils.hasText(status) && !status.equalsIgnoreCase("ALL")) {
            try {
              switch (StockStatus.valueOf(status.trim().toUpperCase())) {
                case IN_STOCK -> predicates.add(cb.greaterThan(availDiff, thresholdVal));
                case LOW_STOCK -> {
                  predicates.add(cb.lessThanOrEqualTo(availDiff, thresholdVal));
                  predicates.add(cb.greaterThan(availDiff, 0));
                }
                case OUT_OF_STOCK -> predicates.add(cb.lessThanOrEqualTo(availDiff, 0));
              }
            } catch (IllegalArgumentException ex) {
              log.debug("Trạng thái tồn kho không hợp lệ để lọc: {}", status);
            }
          }

          return cb.and(predicates.toArray(new Predicate[0]));
        };

    Page<Inventory> pageResult = inventoryRepository.findAll(spec, pageable);

    List<InventoryItemResponse> items =
        pageResult.getContent().stream().map(inventoryMapper::toInventoryItem).toList();

    // Summary tính toán trên toàn bộ kho
    List<Object[]> statsList = inventoryRepository.getInventorySummaryStats();
    int totalOnHand = 0;
    int totalReserved = 0;
    int totalAvailable = 0;
    int lowStockCount = 0;

    if (statsList != null && !statsList.isEmpty() && statsList.get(0) != null) {
      Object[] row = statsList.get(0);
      totalOnHand = ((Number) row[0]).intValue();
      totalReserved = ((Number) row[1]).intValue();
      totalAvailable = ((Number) row[2]).intValue();
      lowStockCount = ((Number) row[3]).intValue();
    }

    InventorySummaryResponse summary =
        InventorySummaryResponse.builder()
            .totalOnHand(totalOnHand)
            .totalReserved(totalReserved)
            .totalAvailable(totalAvailable)
            .lowStockCount(lowStockCount)
            .build();

    return AdminInventoryListResponse.builder()
        .content(items)
        .page(pageResult.getNumber() + 1)
        .size(pageResult.getSize())
        .totalElements(pageResult.getTotalElements())
        .totalPages(pageResult.getTotalPages())
        .hasNext(pageResult.hasNext())
        .summary(summary)
        .build();
  }

  /**
   * API 5.2: [GET] /api/v1/admin/inventories/{varId} — Chi tiết tồn kho biến thể SKU (STAFF /
   * ADMIN)
   */
  @Transactional(readOnly = true)
  public AdminInventoryDetailResponse getInventoryDetail(Long varId) {
    securityHelper.authenticateStaffOrAdmin();

    ProductVariant variant =
        productVariantRepository
            .findById(varId)
            .orElseThrow(
                () ->
                    new AppException(
                        ErrorCode.ERR_VARIANT_NOT_FOUND,
                        "Không tìm thấy dữ liệu tồn kho cho biến thể ID " + varId + "!"));

    Inventory inventory =
        inventoryRepository
            .findByVariant_VariantId(varId)
            .orElseGet(
                () ->
                    Inventory.builder()
                        .variant(variant)
                        .quantity(0)
                        .reservedQuantity(0)
                        .minThreshold(5)
                        .build());

    List<InventoryTransactionItemResponse> recentTxns =
        inventoryTransactionRepository.findTop5ByVariant_VariantIdOrderByTxnIdDesc(varId).stream()
            .map(inventoryMapper::toTransactionItem)
            .toList();

    return inventoryMapper.toInventoryDetail(inventory, variant, recentTxns);
  }

  /**
   * API 5.3: [POST] /api/v1/admin/inventories/adjustments — Lập phiếu kiểm kê điều chỉnh tồn kho
   * MB05 (STAFF / ADMIN)
   */
  @Transactional
  public InventoryAdjustmentResponse adjustInventory(InventoryAdjustmentRequest request) {
    User currentUser = securityHelper.authenticateStaffOrAdmin();

    if (request.getActualCount() == null || request.getActualCount() < 0) {
      throw new AppException(
          ErrorCode.ERR_STOCK_ADJUST_INVALID,
          "Số lượng kiểm kê thực tế không được nhỏ hơn 0!");
    }

    ProductVariant foundVariant = null;
    if (request.getVariantId() != null) {
      foundVariant = productVariantRepository.findById(request.getVariantId()).orElse(null);
    }
    if (foundVariant == null && StringUtils.hasText(request.getSku())) {
      foundVariant = productVariantRepository.findBySku(request.getSku().trim()).orElse(null);
    }
    if (foundVariant == null) {
      String identifier =
          StringUtils.hasText(request.getSku())
              ? "SKU " + request.getSku()
              : "ID " + request.getVariantId();
      throw new AppException(
          ErrorCode.ERR_VARIANT_NOT_FOUND,
          "Không tìm thấy dữ liệu tồn kho cho biến thể " + identifier + "!");
    }

    final ProductVariant variant = foundVariant;
    final Product product = variant.getProduct();
    final String productName = (product != null) ? product.getProductName() : null;

    Inventory inventory =
        inventoryRepository
            .findWithLockByVariantId(variant.getVariantId())
            .orElseGet(
                () ->
                    inventoryRepository.save(
                        Inventory.builder()
                            .variant(variant)
                            .quantity(0)
                            .reservedQuantity(0)
                            .minThreshold(5)
                            .build()));

    int reservedQty = inventory.getReservedQty();
    if (request.getActualCount() < reservedQty) {
      throw new AppException(
          ErrorCode.ERR_STOCK_ADJUST_INVALID,
          "Lỗi toàn vẹn dữ liệu: Số lượng thực tế kiểm kê ("
              + request.getActualCount()
              + ") không được nhỏ hơn số lượng đang giữ chỗ cho khách (reserved_qty = "
              + reservedQty
              + ")!");
    }

    int qtyBefore = inventory.getOnHandQty();
    int qtyActual = request.getActualCount();
    int quantityChange = qtyActual - qtyBefore;
    LocalDateTime now = LocalDateTime.now();

    inventoryRepository.setQuantityAtomic(variant.getVariantId(), qtyActual, now);

    // Sinh mã phiếu kiểm kê MB05-YYYYMMDD-XXXX
    String datePart = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
    String randomSuffix = String.format("%04d", (int) (Math.random() * 9000) + 1000);
    String formCode = "MB05-" + datePart + "-" + randomSuffix;

    // Ghi sổ cái biến động kho bất biến
    InventoryTransaction txn =
        InventoryTransaction.builder()
            .variant(variant)
            .performedBy(currentUser)
            .transactionType(InventoryTransactionType.ADJUST.name())
            .formCode(formCode)
            .quantity(quantityChange)
            .qtyBefore(qtyBefore)
            .qtyAfter(qtyActual)
            .reason(request.getReason())
            .createdAt(now)
            .build();
    txn = inventoryTransactionRepository.save(txn);

    // Ghi Audit Log (D18)
    try {
      auditLogRepository.log(
          currentUser,
          "INVENTORY_ADJUSTMENT",
          "Inventories",
          inventory.getInventoryId(),
          "on_hand_qty: " + qtyBefore,
          "on_hand_qty: " + qtyActual + ", reason: " + request.getReason());
    } catch (Exception e) {
      log.warn("Không thể ghi audit log điều chỉnh kho: {}", e.getMessage());
    }

    String performedByName = inventoryMapper.formatOperatorName(currentUser, "Thủ kho", "Thủ kho");

    int availableQty = Math.max(0, qtyActual - reservedQty);

    return InventoryAdjustmentResponse.builder()
        .adjustmentId(txn.getTxnId())
        .formCode(formCode)
        .variantId(variant.getVariantId())
        .sku(variant.getSku())
        .productName(productName)
        .qtyBefore(qtyBefore)
        .qtyActual(qtyActual)
        .quantityChange(quantityChange)
        .reservedQty(reservedQty)
        .availableQty(availableQty)
        .reason(request.getReason())
        .performedBy(performedByName)
        .performedAt(
            DateTimeUtil.formatIsoInstant(txn.getCreatedAt() != null ? txn.getCreatedAt() : now))
        .build();
  }

  /**
   * API 5.4: [GET] /api/v1/admin/inventories/transactions — Sổ cái biến động kho bất biến (STAFF /
   * ADMIN)
   */
  @Transactional(readOnly = true)
  public PageResponse<InventoryTransactionItemResponse> getInventoryTransactions(
      int page, int size, String formCode, String txnType, String startDate, String endDate) {
    securityHelper.authenticateStaffOrAdmin();

    int safePage = Math.max(page, 1) - 1;
    int safeSize = (size <= 0 || size > 100) ? 10 : size;
    Pageable pageable =
        PageRequest.of(
            safePage,
            safeSize,
            Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "txnId")));

    LocalDate parsedStartDate = null;
    if (StringUtils.hasText(startDate)) {
      try {
        parsedStartDate = LocalDate.parse(startDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
      } catch (DateTimeParseException ex) {
        throw new AppException(
            ErrorCode.ERR_INVALID_DATE_FORMAT,
            "Định dạng ngày lọc startDate không hợp lệ (yêu cầu chuẩn YYYY-MM-DD)!");
      }
    }

    LocalDate parsedEndDate = null;
    if (StringUtils.hasText(endDate)) {
      try {
        parsedEndDate = LocalDate.parse(endDate.trim(), DateTimeFormatter.ISO_LOCAL_DATE);
      } catch (DateTimeParseException ex) {
        throw new AppException(
            ErrorCode.ERR_INVALID_DATE_FORMAT,
            "Định dạng ngày lọc endDate không hợp lệ (yêu cầu chuẩn YYYY-MM-DD)!");
      }
    }

    final LocalDate finalStartDate = parsedStartDate;
    final LocalDate finalEndDate = parsedEndDate;

    Specification<InventoryTransaction> spec =
        (root, query, cb) -> {
          List<Predicate> predicates = new ArrayList<>();

          if (StringUtils.hasText(formCode)) {
            predicates.add(
                cb.like(cb.lower(root.get("formCode")), "%" + formCode.trim().toLowerCase() + "%"));
          }

          if (StringUtils.hasText(txnType)) {
            String normalizedTxnType = txnType.trim().toUpperCase();
            if (InventoryTransactionType.ADJUST.name().equals(normalizedTxnType)
                || "ADJUSTMENT".equals(normalizedTxnType)) {
              predicates.add(
                  cb.upper(root.get("transactionType"))
                      .in(InventoryTransactionType.ADJUST.name(), "ADJUSTMENT"));
            } else {
              predicates.add(cb.equal(cb.upper(root.get("transactionType")), normalizedTxnType));
            }
          }

          if (finalStartDate != null) {
            predicates.add(
                cb.greaterThanOrEqualTo(root.get("createdAt"), finalStartDate.atStartOfDay()));
          }

          if (finalEndDate != null) {
            predicates.add(
                cb.lessThanOrEqualTo(root.get("createdAt"), finalEndDate.atTime(LocalTime.MAX)));
          }

          return cb.and(predicates.toArray(new Predicate[0]));
        };

    Page<InventoryTransaction> pageResult = inventoryTransactionRepository.findAll(spec, pageable);

    List<InventoryTransactionItemResponse> items =
        pageResult.getContent().stream().map(inventoryMapper::toTransactionItem).toList();

    return PageResponse.<InventoryTransactionItemResponse>builder()
        .content(items)
        .page(pageResult.getNumber() + 1)
        .size(pageResult.getSize())
        .totalElements(pageResult.getTotalElements())
        .totalPages(pageResult.getTotalPages())
        .hasNext(pageResult.hasNext())
        .build();
  }

  /**
   * API 5.5: [GET] /api/v1/admin/inventories/low-stock — Cảnh báo biến thể chạm ngưỡng an toàn
   * (STAFF / ADMIN)
   */
  @Transactional(readOnly = true)
  public PageResponse<LowStockItemResponse> getLowStockAlerts(int page, int size) {
    securityHelper.authenticateStaffOrAdmin();

    int safePage = Math.max(page, 1) - 1;
    int safeSize = (size <= 0 || size > 100) ? 10 : size;
    Pageable pageable =
        PageRequest.of(
            safePage,
            safeSize,
            Sort.by(Sort.Direction.ASC, "quantity").and(Sort.by(Sort.Direction.DESC, "updatedAt")));

    Specification<Inventory> spec =
        (root, query, cb) -> {
          var availDiff =
              cb.diff(
                  cb.coalesce(root.get("quantity"), 0),
                  cb.coalesce(root.get("reservedQuantity"), 0));
          var thresholdVal = cb.coalesce(root.get("minThreshold"), 5);
          return cb.lessThanOrEqualTo(availDiff, thresholdVal);
        };

    Page<Inventory> pageResult = inventoryRepository.findAll(spec, pageable);

    List<LowStockItemResponse> items =
        pageResult.getContent().stream().map(inventoryMapper::toLowStockItem).toList();

    return PageResponse.<LowStockItemResponse>builder()
        .content(items)
        .page(pageResult.getNumber() + 1)
        .size(pageResult.getSize())
        .totalElements(pageResult.getTotalElements())
        .totalPages(pageResult.getTotalPages())
        .hasNext(pageResult.hasNext())
        .build();
  }
}
