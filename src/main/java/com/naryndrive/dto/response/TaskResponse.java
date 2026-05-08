package com.naryndrive.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.naryndrive.enums.TaskStatus;
import com.naryndrive.enums.TaskType;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class TaskResponse {
    private UUID taskId;
    private TaskType taskType;
    private TaskStatus status;

    private Double pickupLat;
    private Double pickupLng;
    private Double destLat;
    private Double destLng;

    /**
     * Phone number only exposed when task is ACCEPTED — never in public nearby feed.
     */
    private String phoneNumber;

    private UUID driverDeviceId;
    private Double driverLat;
    private Double driverLng;

    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
    private LocalDateTime assignedAt;
}
