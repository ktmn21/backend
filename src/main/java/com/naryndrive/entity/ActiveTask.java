package com.naryndrive.entity;

import com.naryndrive.enums.Language;
import com.naryndrive.enums.TaskStatus;
import com.naryndrive.enums.TaskType;
import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.Point;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "active_tasks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActiveTask {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "task_id", updatable = false, nullable = false)
    private UUID taskId;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false, length = 10)
    private TaskType taskType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 15)
    @Builder.Default
    private TaskStatus status = TaskStatus.PENDING;

    /**
     * PostGIS GEOGRAPHY point: SRID 4326 (WGS84).
     * Use org.locationtech.jts.geom.Point (hibernate-spatial).
     */
    @Column(name = "pickup_point", nullable = false, columnDefinition = "GEOGRAPHY(POINT, 4326)")
    private Point pickupPoint;

    @Column(name = "dest_point", nullable = false, columnDefinition = "GEOGRAPHY(POINT, 4326)")
    private Point destPoint;

    @Column(name = "phone_number", nullable = false, length = 20)
    private String phoneNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "requester_lang", nullable = false, length = 5)
    @Builder.Default
    private Language requesterLang = Language.ru;

    // --- Driver fields (null until ACCEPTED) ---

    @Column(name = "driver_device_id")
    private UUID driverDeviceId;

    @Column(name = "driver_point", columnDefinition = "GEOGRAPHY(POINT, 4326)")
    private Point driverPoint;

    @Column(name = "last_driver_update")
    private LocalDateTime lastDriverUpdate;

    // --- Lifecycle timestamps ---

    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "expires_at", nullable = false)
    @Builder.Default
    private LocalDateTime expiresAt = LocalDateTime.now().plusHours(2);

    @Version
    @Column(name = "version", nullable = false)
    private Long version;
}
