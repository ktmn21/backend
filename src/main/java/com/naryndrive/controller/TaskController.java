package com.naryndrive.controller;

import com.naryndrive.dto.request.AcceptTaskRequest;
import com.naryndrive.dto.request.CreateTaskRequest;
import com.naryndrive.dto.request.UpdateLocationRequest;
import com.naryndrive.dto.response.ApiResponse;
import com.naryndrive.dto.response.NearbyTaskSummary;
import com.naryndrive.dto.response.TaskResponse;
import com.naryndrive.service.TaskService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/tasks")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;

    /**
     * POST /api/tasks
     * Passenger creates a ride or delivery request.
     */
    @PostMapping
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @Valid @RequestBody CreateTaskRequest request,
            HttpServletRequest httpRequest) {

        TaskResponse response = taskService.createTask(request, httpRequest.getRemoteAddr());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Task created successfully", response));
    }

    /**
     * GET /api/tasks/nearby?lat=&lng=&radiusKm=
     * Driver fetches pending tasks within radius.
     */
    @GetMapping("/nearby")
    public ResponseEntity<ApiResponse<List<NearbyTaskSummary>>> getNearbyTasks(
            @RequestParam @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double lat,
            @RequestParam @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double lng,
            @RequestParam(defaultValue = "5.0") @Positive Double radiusKm) {

        List<NearbyTaskSummary> tasks = taskService.findNearbyTasks(lat, lng, radiusKm);
        return ResponseEntity.ok(ApiResponse.ok(tasks));
    }

    /**
     * GET /api/tasks/{taskId}
     * Fetch a single task. Phone number revealed only if ACCEPTED.
     */
    @GetMapping("/{taskId}")
    public ResponseEntity<ApiResponse<TaskResponse>> getTask(
            @PathVariable UUID taskId) {

        return ResponseEntity.ok(ApiResponse.ok(taskService.getTask(taskId)));
    }

    /**
     * POST /api/tasks/{taskId}/accept
     * Driver accepts a pending task.
     */
    @PostMapping("/{taskId}/accept")
    public ResponseEntity<ApiResponse<TaskResponse>> acceptTask(
            @PathVariable UUID taskId,
            @Valid @RequestBody AcceptTaskRequest request) {

        return ResponseEntity.ok(
                ApiResponse.ok("Task accepted", taskService.acceptTask(taskId, request)));
    }

    /**
     * POST /api/tasks/{taskId}/complete
     * Driver marks task as complete.
     */
    @PostMapping("/{taskId}/complete")
    public ResponseEntity<ApiResponse<TaskResponse>> completeTask(
            @PathVariable UUID taskId,
            @RequestParam @NotNull UUID driverDeviceId) {

        return ResponseEntity.ok(
                ApiResponse.ok("Task completed", taskService.completeTask(taskId, driverDeviceId)));
    }

    /**
     * POST /api/tasks/{taskId}/cancel
     * Passenger or driver cancels the task.
     */
    @PostMapping("/{taskId}/cancel")
    public ResponseEntity<ApiResponse<TaskResponse>> cancelTask(
            @PathVariable UUID taskId,
            @RequestParam @NotNull UUID deviceId) {

        return ResponseEntity.ok(
                ApiResponse.ok("Task cancelled", taskService.cancelTask(taskId, deviceId)));
    }

    /**
     * POST /api/tasks/{taskId}/location
     * Driver pushes GPS update (REST fallback; primary path is WebSocket).
     * Throttle client-side to every 5–10 seconds.
     */
    @PostMapping("/{taskId}/location")
    public ResponseEntity<ApiResponse<Void>> updateLocation(
            @PathVariable UUID taskId,
            @Valid @RequestBody UpdateLocationRequest request) {

        taskService.updateDriverLocation(taskId, request);
        return ResponseEntity.ok(ApiResponse.ok("Location updated", null));
    }
}
