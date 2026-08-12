package com.nova.backend.notification;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Spring Data JPA Repository for NotificationItem.
 */
@Repository
public interface NotificationRepository extends JpaRepository<NotificationItem, Long> {

    List<NotificationItem> findAllByOrderByCreatedAtDesc();

    long countByReadFalse();

    List<NotificationItem> findByReadFalse();
}
