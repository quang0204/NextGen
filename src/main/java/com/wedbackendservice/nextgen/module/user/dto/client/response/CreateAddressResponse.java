package com.wedbackendservice.nextgen.module.user.dto.client.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;
import lombok.experimental.FieldDefaults;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateAddressResponse {
  Long addressId;
  Long userId;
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
