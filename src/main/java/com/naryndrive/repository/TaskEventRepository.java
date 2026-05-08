package com.naryndrive.repository;

import com.naryndrive.entity.TaskEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TaskEventRepository extends JpaRepository<TaskEvent, UUID> {
    List<TaskEvent> findByTask_TaskIdOrderByCreatedAtAsc(UUID taskId);
}
