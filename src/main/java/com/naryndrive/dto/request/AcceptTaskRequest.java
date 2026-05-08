package com.naryndrive.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class AcceptTaskRequest {

    @NotNull(message = "driverDeviceId is required")
    private UUID driverDeviceId;

    @NotNull @jakarta.validation.constraints.DecimalMin("-90.0") @jakarta.validation.constraints.DecimalMax("90.0")
    private Double driverLat;

    @NotNull @jakarta.validation.constraints.DecimalMin("-180.0") @jakarta.validation.constraints.DecimalMax("180.0")
    private Double driverLng;
}
