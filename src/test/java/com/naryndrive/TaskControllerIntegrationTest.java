package com.naryndrive;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.naryndrive.dto.request.CreateTaskRequest;
import com.naryndrive.enums.Language;
import com.naryndrive.enums.TaskType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TaskControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4")
                           .asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("naryndrive_test")
            .withUsername("naryndrive")
            .withPassword("naryndrive");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void createTask_validRequest_returns201() throws Exception {
        CreateTaskRequest req = new CreateTaskRequest();
        req.setTaskType(TaskType.RIDE);
        req.setPickupLat(41.4265);
        req.setPickupLng(75.9912);
        req.setDestLat(41.4310);
        req.setDestLng(75.9980);
        req.setPhoneNumber("+996700123456");
        req.setDeviceId(UUID.randomUUID());
        req.setLang(Language.ru);

        mockMvc.perform(post("/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.taskId").exists())
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void createTask_missingPhone_returns400() throws Exception {
        CreateTaskRequest req = new CreateTaskRequest();
        req.setTaskType(TaskType.DELIVERY);
        req.setPickupLat(41.4265);
        req.setPickupLng(75.9912);
        req.setDestLat(41.4310);
        req.setDestLng(75.9980);
        req.setDeviceId(UUID.randomUUID());
        // phoneNumber intentionally missing

        mockMvc.perform(post("/tasks")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void getNearbyTasks_validCoords_returns200() throws Exception {
        mockMvc.perform(get("/tasks/nearby")
                .param("lat", "41.4265")
                .param("lng", "75.9912")
                .param("radiusKm", "5.0"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray());
    }
}
