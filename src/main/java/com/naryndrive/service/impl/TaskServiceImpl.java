package com.naryndrive.service.impl;

import com.naryndrive.dto.request.AcceptTaskRequest;
import com.naryndrive.dto.request.CreateTaskRequest;
import com.naryndrive.dto.request.UpdateLocationRequest;
import com.naryndrive.dto.response.LocationBroadcast;
import com.naryndrive.dto.response.NearbyTaskSummary;
import com.naryndrive.dto.response.TaskResponse;
import com.naryndrive.entity.ActiveTask;
import com.naryndrive.entity.TaskEvent;
import com.naryndrive.enums.TaskStatus;
import com.naryndrive.exception.TaskConflictException;
import com.naryndrive.exception.TaskNotFoundException;
import com.naryndrive.repository.ActiveTaskRepository;
import com.naryndrive.repository.TaskEventRepository;
import com.naryndrive.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskServiceImpl implements TaskService {

    private final ActiveTaskRepository taskRepository;
    private final TaskEventRepository eventRepository;
    private final SimpMessagingTemplate messagingTemplate;

    @Value("${app.task.max-radius-km:15}")
    private double maxRadiusKm;

    @Value("${app.task.expiry-hours:2}")
    private int expiryHours;

    @Value("${app.task.max-active-per-device:1}")
    private int maxActivePerDevice;

    // WGS84 geometry factory (SRID 4326)
    private static final GeometryFactory GF =
            new GeometryFactory(new PrecisionModel(), 4326);

    // ─── CREATE ──────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public TaskResponse createTask(CreateTaskRequest req, String deviceIpHint) {
        long activeCount = taskRepository.countByDeviceIdAndStatus(
                req.getDeviceId(), TaskStatus.PENDING);
        if (activeCount >= maxActivePerDevice) {
            throw new TaskConflictException(
                "You already have an active request. Complete or cancel it first.");
        }

        ActiveTask task = ActiveTask.builder()
                .deviceId(req.getDeviceId())
                .taskType(req.getTaskType())
                .status(TaskStatus.PENDING)
                .pickupPoint(makePoint(req.getPickupLng(), req.getPickupLat()))
                .destPoint(makePoint(req.getDestLng(), req.getDestLat()))
                .phoneNumber(req.getPhoneNumber())
                .requesterLang(req.getLang())
                .expiresAt(LocalDateTime.now().plusHours(expiryHours))
                .build();

        task = taskRepository.save(task);
        recordEvent(task, "TASK_CREATED", req.getDeviceId(), null);
        log.info("Task created: {} type={} device={}", task.getTaskId(), task.getTaskType(), req.getDeviceId());
        return toResponse(task, false);
    }

    // ─── NEARBY ──────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public List<NearbyTaskSummary> findNearbyTasks(double lat, double lng, double radiusKm) {
        double clampedKm = Math.min(radiusKm, maxRadiusKm);
        double radiusMetres = clampedKm * 1000.0;

        return taskRepository.findNearbyPending(lat, lng, radiusMetres)
                .stream()
                .map(t -> toSummary(t, lat, lng))
                .toList();
    }

    // ─── GET ─────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public TaskResponse getTask(UUID taskId) {
        ActiveTask task = findOrThrow(taskId);
        boolean revealPhone = task.getStatus() == TaskStatus.ACCEPTED
                || task.getStatus() == TaskStatus.COMPLETED;
        return toResponse(task, revealPhone);
    }

    // ─── ACCEPT ──────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public TaskResponse acceptTask(UUID taskId, AcceptTaskRequest req) {
        ActiveTask task = findOrThrow(taskId);

        if (task.getStatus() != TaskStatus.PENDING) {
            throw new TaskConflictException(
                "Task is no longer available. Status: " + task.getStatus());
        }

        task.setStatus(TaskStatus.ACCEPTED);
        task.setDriverDeviceId(req.getDriverDeviceId());
        task.setDriverPoint(makePoint(req.getDriverLng(), req.getDriverLat()));
        task.setAssignedAt(LocalDateTime.now());
        task.setLastDriverUpdate(LocalDateTime.now());

        task = taskRepository.save(task);
        recordEvent(task, "TASK_ACCEPTED", req.getDriverDeviceId(), null);
        log.info("Task {} accepted by driver {}", taskId, req.getDriverDeviceId());

        // Broadcast initial driver position to passenger
        broadcastLocation(task);
        return toResponse(task, true);
    }

    // ─── COMPLETE ────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public TaskResponse completeTask(UUID taskId, UUID driverDeviceId) {
        ActiveTask task = findOrThrow(taskId);

        if (task.getStatus() != TaskStatus.ACCEPTED) {
            throw new TaskConflictException("Cannot complete task with status: " + task.getStatus());
        }
        if (!driverDeviceId.equals(task.getDriverDeviceId())) {
            throw new TaskConflictException("Only the assigned driver can complete this task.");
        }

        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());
        // Obfuscate phone number on completion for privacy
        task.setPhoneNumber(maskPhone(task.getPhoneNumber()));

        task = taskRepository.save(task);
        recordEvent(task, "TASK_COMPLETED", driverDeviceId, null);
        log.info("Task {} completed by driver {}", taskId, driverDeviceId);
        return toResponse(task, false);
    }

    // ─── CANCEL ──────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public TaskResponse cancelTask(UUID taskId, UUID deviceId) {
        ActiveTask task = findOrThrow(taskId);

        boolean isRequester = deviceId.equals(task.getDeviceId());
        boolean isDriver = deviceId.equals(task.getDriverDeviceId());

        if (!isRequester && !isDriver) {
            throw new TaskConflictException("You are not a participant of this task.");
        }
        if (task.getStatus() == TaskStatus.COMPLETED || task.getStatus() == TaskStatus.EXPIRED) {
            throw new TaskConflictException("Cannot cancel a task that is already " + task.getStatus());
        }

        task.setStatus(TaskStatus.CANCELLED);
        task = taskRepository.save(task);
        recordEvent(task, "TASK_CANCELLED", deviceId, Map.of("cancelledBy", deviceId.toString()));
        log.info("Task {} cancelled by device {}", taskId, deviceId);
        return toResponse(task, false);
    }

    // ─── UPDATE DRIVER LOCATION ───────────────────────────────────────────────

    @Override
    @Transactional
    public void updateDriverLocation(UUID taskId, UpdateLocationRequest req) {
        ActiveTask task = findOrThrow(taskId);

        if (task.getStatus() != TaskStatus.ACCEPTED) {
            throw new TaskConflictException("Task is not in ACCEPTED state.");
        }
        if (!req.getDriverDeviceId().equals(task.getDriverDeviceId())) {
            throw new TaskConflictException("Only the assigned driver can broadcast location.");
        }

        task.setDriverPoint(makePoint(req.getLng(), req.getLat()));
        task.setLastDriverUpdate(LocalDateTime.now());
        taskRepository.save(task);

        broadcastLocation(task);
    }

    // ─── HELPERS ─────────────────────────────────────────────────────────────

    private ActiveTask findOrThrow(UUID taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new TaskNotFoundException(taskId));
    }

    private static Point makePoint(double lng, double lat) {
        // JTS uses (x=longitude, y=latitude)
        Point p = GF.createPoint(new Coordinate(lng, lat));
        p.setSRID(4326);
        return p;
    }

    private void broadcastLocation(ActiveTask task) {
        if (task.getDriverPoint() == null) return;
        LocationBroadcast broadcast = new LocationBroadcast(
                task.getTaskId(),
                task.getDriverPoint().getY(),   // lat
                task.getDriverPoint().getX(),   // lng
                System.currentTimeMillis()
        );
        messagingTemplate.convertAndSend(
                "/topic/task/" + task.getTaskId(), broadcast);
    }

    private void recordEvent(ActiveTask task, String eventType, UUID actor, Map<String, Object> payload) {
        eventRepository.save(TaskEvent.builder()
                .task(task)
                .eventType(eventType)
                .actorDeviceId(actor)
                .payload(payload)
                .build());
    }

    /** Replace middle digits with asterisks for privacy after completion. */
    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 5) return "***";
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 2);
    }

    private TaskResponse toResponse(ActiveTask t, boolean revealPhone) {
        Point dp = t.getDriverPoint();
        return TaskResponse.builder()
                .taskId(t.getTaskId())
                .taskType(t.getTaskType())
                .status(t.getStatus())
                .pickupLat(t.getPickupPoint().getY())
                .pickupLng(t.getPickupPoint().getX())
                .destLat(t.getDestPoint().getY())
                .destLng(t.getDestPoint().getX())
                .phoneNumber(revealPhone ? t.getPhoneNumber() : null)
                .driverDeviceId(t.getDriverDeviceId())
                .driverLat(dp != null ? dp.getY() : null)
                .driverLng(dp != null ? dp.getX() : null)
                .createdAt(t.getCreatedAt())
                .expiresAt(t.getExpiresAt())
                .assignedAt(t.getAssignedAt())
                .build();
    }

    private NearbyTaskSummary toSummary(ActiveTask t, double driverLat, double driverLng) {
        // Haversine approximation for display distance (PostGIS result already ordered by it)
        double distMetres = haversineMetres(
                driverLat, driverLng,
                t.getPickupPoint().getY(), t.getPickupPoint().getX());
        return NearbyTaskSummary.builder()
                .taskId(t.getTaskId())
                .taskType(t.getTaskType())
                .pickupLat(t.getPickupPoint().getY())
                .pickupLng(t.getPickupPoint().getX())
                .destLat(t.getDestPoint().getY())
                .destLng(t.getDestPoint().getX())
                .distanceMetres(Math.round(distMetres * 10.0) / 10.0)
                .build();
    }

    private static double haversineMetres(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                 * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
