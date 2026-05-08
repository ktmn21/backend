package com.naryndrive.dto.response;

import com.naryndrive.enums.TaskType;
import lombok.Builder;
import lombok.Data;

import java.util.UUID;

/**
 * Lightweight projection for the Driver's Radar map.
 * Phone number intentionally OMITTED — revealed only after accept.
 */
@Data
@Builder
public class NearbyTaskSummary {
    private UUID taskId;
    private TaskType taskType;
    private Double pickupLat;
    private Double pickupLng;
    private Double destLat;
    private Double destLng;
    /** Distance from the querying driver in metres */
    private Double distanceMetres;
}
