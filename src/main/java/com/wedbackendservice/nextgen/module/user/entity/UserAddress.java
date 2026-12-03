package com.wedbackendservice.nextgen.module.user.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "user_addresses")
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class UserAddress {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long addressId;

  @ManyToOne(fetch = FetchType.LAZY)
  User user;

  String recipientName;
  String phone;
  String provinceCode;
  String provinceName;
  String wardCode;
  String wardName;
  String streetDetail;
  String addressLine;
  Boolean isDefault;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
