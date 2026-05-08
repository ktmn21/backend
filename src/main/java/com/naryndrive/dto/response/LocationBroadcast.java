package com.naryndrive.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.UUID;

/**
 * Pushed over WebSocket to /topic/task/{taskId} whenever driver location updates.
 */
@Data
@AllArgsConstructor
public class LocationBroadcast {
    private UUID taskId;
    private Double lat;
    private Double lng;
    private long timestamp;
}
