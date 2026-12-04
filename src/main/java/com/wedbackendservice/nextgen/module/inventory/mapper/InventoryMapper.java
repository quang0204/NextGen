package com.wedbackendservice.nextgen.module.inventory.mapper;

import com.wedbackendservice.nextgen.core.util.DateTimeUtil;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.AdminInventoryDetailResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.InventoryItemResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.InventoryTransactionItemResponse;
import com.wedbackendservice.nextgen.module.inventory.dto.portal.response.LowStockItemResponse;
import com.wedbackendservice.nextgen.module.inventory.entity.Inventory;
import com.wedbackendservice.nextgen.module.inventory.entity.InventoryTransaction;
import com.wedbackendservice.nextgen.module.inventory.enums.StockStatus;
import com.wedbackendservice.nextgen.module.product.entity.ProductVariant;
import com.wedbackendservice.nextgen.module.user.entity.User;
import java.math.BigDecimal;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.util.StringUtils;

@Mapper(
    componentModel = "spring",
    imports = {DateTimeUtil.class, StringUtils.class})
public interface InventoryMapper {

  @Mapping(source = "variant.variantId", target = "variantId")
  @Mapping(source = "variant.product.productId", target = "productId")
  @Mapping(source = "variant.product.productName", target = "productName")
  @Mapping(source = "variant.sku", target = "sku")
  @Mapping(source = "variant.color", target = "color")
  @Mapping(source = "variant.romGb", target = "romGb")
  @Mapping(target = "onHandQty", expression = "java(inv.getOnHandQty())")
  @Mapping(target = "reservedQty", expression = "java(inv.getReservedQty())")
  @Mapping(target = "availableQty", expression = "java(inv.getAvailableQty())")
  @Mapping(target = "minThreshold", expression = "java(inv.getMinThreshold())")
  @Mapping(target = "status", expression = "java(determineStatus(inv.getAvailableQty(), inv.getMinThreshold()))")
  @Mapping(target = "updatedAt", expression = "java(DateTimeUtil.formatIsoInstant(inv.getUpdatedAt()))")
  InventoryItemResponse toInventoryItem(Inventory inv);

  @Mapping(source = "variant.sku", target = "sku")
  @Mapping(source = "variant.product.productName", target = "productName")
  @Mapping(source = "quantity", target = "quantityChange")
  @Mapping(source = "order.orderId", target = "orderId")
  @Mapping(
      target = "formCode",
      expression = "java(StringUtils.hasText(txn.getFormCode()) ? txn.getFormCode() : \"MB03\")")
  @Mapping(
      target = "txnType",
      expression = "java(txn.getTransactionType() != null ? txn.getTransactionType() : \"EXPORT\")")
  @Mapping(
      target = "performedBy",
      expression = "java(formatOperatorName(txn.getPerformedBy(), \"Hệ thống\", \"Thủ kho\"))")
  @Mapping(target = "performedAt", expression = "java(DateTimeUtil.formatIsoInstant(txn.getCreatedAt()))")
  InventoryTransactionItemResponse toTransactionItem(InventoryTransaction txn);

  @Mapping(source = "variant.variantId", target = "variantId")
  @Mapping(source = "variant.product.productId", target = "productId")
  @Mapping(source = "variant.product.productName", target = "productName")
  @Mapping(source = "variant.sku", target = "sku")
  @Mapping(source = "variant.color", target = "color")
  @Mapping(target = "onHandQty", expression = "java(inv.getOnHandQty())")
  @Mapping(target = "reservedQty", expression = "java(inv.getReservedQty())")
  @Mapping(target = "availableQty", expression = "java(inv.getAvailableQty())")
  @Mapping(target = "minThreshold", expression = "java(inv.getMinThreshold())")
  @Mapping(target = "deficit", expression = "java(Math.max(0, inv.getMinThreshold() - inv.getAvailableQty()))")
  @Mapping(
      target = "status",
      expression = "java(inv.getAvailableQty() <= 0 ? \"OUT_OF_STOCK\" : \"LOW_STOCK\")")
  @Mapping(
      target = "recommendImportQty",
      expression = "java(Math.max(10, Math.max(0, inv.getMinThreshold() - inv.getAvailableQty()) + 15))")
  LowStockItemResponse toLowStockItem(Inventory inv);

  @Mapping(source = "inv.inventoryId", target = "inventoryId")
  @Mapping(source = "variant.variantId", target = "variantId")
  @Mapping(source = "variant.product.productId", target = "productId")
  @Mapping(source = "variant.product.productName", target = "productName")
  @Mapping(source = "variant.sku", target = "sku")
  @Mapping(source = "variant.color", target = "color")
  @Mapping(source = "variant.ramGb", target = "ramGb")
  @Mapping(source = "variant.romGb", target = "romGb")
  @Mapping(
      target = "connectionType",
      expression = "java(variant.getConnectionType() != null ? variant.getConnectionType() : \"5G\")")
  @Mapping(target = "listPrice", expression = "java(resolveListPrice(variant))")
  @Mapping(target = "onHandQty", expression = "java(inv.getOnHandQty())")
  @Mapping(target = "reservedQty", expression = "java(inv.getReservedQty())")
  @Mapping(target = "availableQty", expression = "java(inv.getAvailableQty())")
  @Mapping(target = "minThreshold", expression = "java(inv.getMinThreshold())")
  @Mapping(target = "status", expression = "java(determineStatus(inv.getAvailableQty(), inv.getMinThreshold()))")
  @Mapping(source = "recentTransactions", target = "recentTransactions")
  @Mapping(target = "updatedAt", expression = "java(DateTimeUtil.formatIsoInstant(inv.getUpdatedAt()))")
  AdminInventoryDetailResponse toInventoryDetail(
      Inventory inv,
      ProductVariant variant,
      List<InventoryTransactionItemResponse> recentTransactions);

  default String determineStatus(int availableQty, int minThreshold) {
    if (availableQty <= 0) {
      return StockStatus.OUT_OF_STOCK.name();
    }
    if (availableQty <= minThreshold) {
      return StockStatus.LOW_STOCK.name();
    }
    return StockStatus.IN_STOCK.name();
  }

  default BigDecimal resolveListPrice(ProductVariant variant) {
    if (variant == null) {
      return BigDecimal.ZERO;
    }
    if (variant.getCompareAtPrice() != null
        && variant.getCompareAtPrice().compareTo(BigDecimal.ZERO) > 0) {
      return variant.getCompareAtPrice();
    }
    return variant.getPrice();
  }

  default String formatOperatorName(User user, String nullUserFallback, String defaultRoleLabel) {
    if (user == null) {
      return nullUserFallback;
    }
    if (user.getFullName() == null) {
      return defaultRoleLabel;
    }
    String roleLabel = user.getRole() != null ? user.getRole().name() : defaultRoleLabel;
    return user.getFullName() + " (" + roleLabel + ")";
  }
}
