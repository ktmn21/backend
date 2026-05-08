package com.naryndrive.websocket;

import com.naryndrive.dto.request.UpdateLocationRequest;
import com.naryndrive.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Controller;

import java.util.UUID;

/**
 * Handles WebSocket STOMP messages from the driver app.
 * Client publishes to: /app/task/{taskId}/location
 * Server broadcasts to: /topic/task/{taskId}
 */
@Controller
@RequiredArgsConstructor
@Slf4j
public class LocationWebSocketController {

    private final TaskService taskService;

    @MessageMapping("/task/{taskId}/location")
    public void handleLocationUpdate(
            @DestinationVariable UUID taskId,
            @Valid @Payload UpdateLocationRequest request) {

        log.debug("WS location update task={} lat={} lng={}",
                taskId, request.getLat(), request.getLng());
        taskService.updateDriverLocation(taskId, request);
    }
}
