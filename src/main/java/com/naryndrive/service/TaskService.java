package com.naryndrive.service;

import com.naryndrive.dto.request.AcceptTaskRequest;
import com.naryndrive.dto.request.CreateTaskRequest;
import com.naryndrive.dto.request.UpdateLocationRequest;
import com.naryndrive.dto.response.NearbyTaskSummary;
import com.naryndrive.dto.response.TaskResponse;

import java.util.List;
import java.util.UUID;

public interface TaskService {

    TaskResponse createTask(CreateTaskRequest request, String deviceIpHint);

    List<NearbyTaskSummary> findNearbyTasks(double lat, double lng, double radiusKm);

    TaskResponse getTask(UUID taskId);

    TaskResponse acceptTask(UUID taskId, AcceptTaskRequest request);

    TaskResponse completeTask(UUID taskId, UUID driverDeviceId);

    TaskResponse cancelTask(UUID taskId, UUID deviceId);

    void updateDriverLocation(UUID taskId, UpdateLocationRequest request);
}
