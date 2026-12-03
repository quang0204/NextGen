package com.wedbackendservice.nextgen.module.user.dto.client.response;

import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserAddressItemResponse {
  Long addressId;
  String recipientName;
  String phone;
  String provinceCode;
  String provinceName;
  String wardCode;
  String wardName;
  String streetDetail;
  String addressLine;
  Boolean isDefault;
}
