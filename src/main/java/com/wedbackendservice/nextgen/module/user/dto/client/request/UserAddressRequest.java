package com.wedbackendservice.nextgen.module.user.dto.client.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserAddressRequest {
  @NotBlank(message = "Tên người nhận không được để trống")
  String recipientName;

  @NotBlank(message = "Số điện thoại không được để trống")
  @Pattern(regexp = "^(0|\\+84)[0-9]{9}$", message = "Số điện thoại không hợp lệ")
  String phone;

  @NotBlank(message = "Vui lòng chọn Tỉnh/Thành phố")
  String provinceCode;

  @NotBlank(message = "Tên Tỉnh/Thành phố không được để trống")
  String provinceName;

  @NotBlank(message = "Vui lòng chọn Xã/Phường")
  String wardCode;

  @NotBlank(message = "Tên Xã/Phường không được để trống")
  String wardName;

  @NotBlank(message = "Địa chỉ chi tiết không được để trống")
  String streetDetail;

  String addressLine;

  Boolean isDefault;
}
