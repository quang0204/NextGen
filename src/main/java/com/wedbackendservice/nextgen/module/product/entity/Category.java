package com.wedbackendservice.nextgen.module.product.entity;

import com.wedbackendservice.nextgen.module.product.dto.client.response.VariantSchemaField;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.List;
import lombok.*;
import lombok.experimental.FieldDefaults;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(
    name = "categories",
    uniqueConstraints = {@UniqueConstraint(name = "uk_categories_slug", columnNames = "slug")})
@EntityListeners(AuditingEntityListener.class)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Category {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long categoryId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "parent_category_id")
  Category parent;

  String categoryName;
  String description;

  @Column(unique = true)
  String slug;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "variant_schema", columnDefinition = "json")
  List<VariantSchemaField> variantSchema;

  @Builder.Default Boolean isActive = true;

  @CreatedDate LocalDateTime createdAt;

  @LastModifiedDate LocalDateTime updatedAt;
}
