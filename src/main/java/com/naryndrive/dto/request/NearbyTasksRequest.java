package com.naryndrive.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class NearbyTasksRequest {

    @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
    private Double lat;

    @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
    private Double lng;

    /** Radius in kilometres. Capped server-side at app.task.max-radius-km */
    @Positive
    private Double radiusKm = 5.0;
}
