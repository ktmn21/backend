package com.naryndrive.dto.request;

import com.naryndrive.enums.Language;
import com.naryndrive.enums.TaskType;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateTaskRequest {

    @NotNull(message = "taskType is required")
    private TaskType taskType;

    @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
    private Double pickupLat;

    @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
    private Double pickupLng;

    @NotNull @DecimalMin("-90.0") @DecimalMax("90.0")
    private Double destLat;

    @NotNull @DecimalMin("-180.0") @DecimalMax("180.0")
    private Double destLng;

    @NotBlank(message = "phoneNumber is required")
    @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "Invalid phone number format")
    private String phoneNumber;

    @NotNull(message = "deviceId is required")
    private java.util.UUID deviceId;

    private Language lang = Language.ru;
}
