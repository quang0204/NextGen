package com.wedbackendservice.nextgen.module.shipment.controller.portal;

import com.wedbackendservice.nextgen.core.dto.ApiResponse;
import com.wedbackendservice.nextgen.core.dto.PageResponse;
import com.wedbackendservice.nextgen.module.shipment.dto.portal.request.ShipmentFailDeliveryRequest;
import com.wedbackendservice.nextgen.module.shipment.dto.portal.request.ShipmentStatusUpdateRequest;
import com.wedbackendservice.nextgen.module.shipment.dto.portal.response.AdminShipmentItemResponse;
import com.wedbackendservice.nextgen.module.shipment.dto.portal.response.ShipmentFailDeliveryResponse;
import com.wedbackendservice.nextgen.module.shipment.dto.portal.response.ShipmentStatusSyncResponse;
import com.wedbackendservice.nextgen.module.shipment.service.ShipmentsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/shipments")
@RequiredArgsConstructor
public class AdminShipmentsController {

  private final ShipmentsService shipmentsService;

  /** API 9.2: Quản trị danh sách vận đơn (Admin Portal) (STAFF / ADMIN) */
  @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
  @GetMapping
  public ApiResponse<PageResponse<AdminShipmentItemResponse>> getAdminShipments(
      @RequestParam(defaultValue = "1") int page,
      @RequestParam(defaultValue = "10") int size,
      @RequestParam(required = false) String carrier,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String search) {
    return ApiResponse.ok(shipmentsService.getAdminShipments(page, size, carrier, status, search));
  }

  /** API 9.2b: Thống kê tổng số lượng vận đơn theo trạng thái toàn hệ thống (STAFF / ADMIN) */
  @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
  @GetMapping("/summary")
  public ApiResponse<java.util.Map<String, Long>> getAdminShipmentSummary() {
    return ApiResponse.ok(shipmentsService.getAdminShipmentSummary());
  }

  /** API 9.3: Cập nhật trạng thái vận đơn & Tự động đồng bộ 2 chiều (STAFF / ADMIN) */
  @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
  @PutMapping("/{id}/status")
  public ApiResponse<ShipmentStatusSyncResponse> updateShipmentStatus(
      @PathVariable Long id, @Valid @RequestBody ShipmentStatusUpdateRequest request) {
    return ApiResponse.ok(
        "Cập nhật tiến trình vận đơn thành công. Trạng thái Đơn hàng đã được tự động đồng bộ!",
        shipmentsService.updateShipmentStatus(id, request));
  }

  /** API 9.4: Xử lý giao hàng thất bại, chuyển đơn sang Đang hoàn về chờ kho kiểm nhận (STAFF / ADMIN) */
  @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
  @PostMapping("/{id}/fail-delivery")
  public ApiResponse<ShipmentFailDeliveryResponse> failDelivery(
      @PathVariable Long id, @Valid @RequestBody ShipmentFailDeliveryRequest request) {
    return ApiResponse.ok(
        "Đã ghi nhận giao hàng thất bại. Đơn hàng đã chuyển sang trạng thái Đang hoàn về, chờ kho xác nhận nhập lại tồn kho.",
        shipmentsService.failDelivery(id, request));
  }
}
