package com.naryndrive.repository;

import com.naryndrive.entity.ActiveTask;
import com.naryndrive.enums.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ActiveTaskRepository extends JpaRepository<ActiveTask, UUID> {

    /**
     * Find all PENDING tasks within a given radius (metres) of a point,
     * ordered by distance ascending. Uses PostGIS ST_DWithin on geography.
     */
    @Query(value = """
        SELECT t.*
        FROM active_tasks t
        WHERE t.status = 'PENDING'
          AND ST_DWithin(
                t.pickup_point,
                ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography,
                :radiusMetres
              )
        ORDER BY ST_Distance(
                    t.pickup_point,
                    ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography
                 ) ASC
        """, nativeQuery = true)
    List<ActiveTask> findNearbyPending(
            @Param("lat") double lat,
            @Param("lng") double lng,
            @Param("radiusMetres") double radiusMetres
    );

    /**
     * Count how many PENDING tasks a device currently has.
     * Used to enforce max-one-active-task-per-device rule.
     */
    long countByDeviceIdAndStatus(UUID deviceId, TaskStatus status);

    /**
     * Find the active (non-terminal) task for a device.
     */
    Optional<ActiveTask> findByTaskIdAndStatusNot(UUID taskId, TaskStatus status);

    /**
     * Bulk-expire tasks whose expiry time has passed and are still PENDING.
     */
    @Modifying
    @Query("""
        UPDATE ActiveTask t
        SET t.status = com.naryndrive.enums.TaskStatus.EXPIRED
        WHERE t.status = com.naryndrive.enums.TaskStatus.PENDING
          AND t.expiresAt < :now
        """)
    int expireOverdueTasks(@Param("now") LocalDateTime now);

    /**
     * Find tasks for a specific driver that are ACCEPTED (for tracking).
     */
    List<ActiveTask> findByDriverDeviceIdAndStatus(UUID driverDeviceId, TaskStatus status);
}
