package com.naryndrive.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.UUID;

@Data
public class UpdateLocationRequest {

    @NotNull
    private UUID driverDeviceId;

    @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
    private Double lat;

    @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
    private Double lng;
}
