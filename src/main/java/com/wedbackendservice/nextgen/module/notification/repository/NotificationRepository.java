package com.wedbackendservice.nextgen.module.notification.repository;

import com.wedbackendservice.nextgen.module.notification.entity.Notification;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
  @Query("SELECT n FROM Notification n WHERE n.user.userId = :userId ORDER BY n.createdAt DESC")
  List<Notification> findByUserIdOrderByCreatedAtDesc(@Param("userId") Long userId);

  @EntityGraph(attributePaths = {"order"})
  Page<Notification> findByUser_UserId(Long userId, Pageable pageable);

  long countByUser_UserIdAndIsReadFalse(Long userId);

  @Modifying
  @Query(
      "UPDATE Notification n SET n.isRead = true WHERE n.user.userId = :userId AND n.isRead = false")
  int markAllAsRead(@Param("userId") Long userId);
}
