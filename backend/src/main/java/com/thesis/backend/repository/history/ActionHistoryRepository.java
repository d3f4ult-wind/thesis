package com.thesis.backend.repository.history;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.thesis.backend.entity.history.ActionHistory;

public interface ActionHistoryRepository extends JpaRepository<ActionHistory, UUID> {
}
