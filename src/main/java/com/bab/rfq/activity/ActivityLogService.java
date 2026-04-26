package com.bab.rfq.activity;

import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class ActivityLogService {

    private final ActivityLogRepository repo;

    public ActivityLogService(ActivityLogRepository repo) {
        this.repo = repo;
    }

    public void log(Long rfqId, EventType type, Long actorUserId, String description) {
        log(rfqId, type, actorUserId, description, null);
    }

    public void log(Long rfqId, EventType type, Long actorUserId, String description, String metadataJson) {
        ActivityLog a = new ActivityLog();
        a.setRfqId(rfqId);
        a.setEventType(type);
        a.setActorUserId(actorUserId);
        a.setDescription(description);
        a.setMetadataJson(metadataJson);
        a.setCreatedAt(Instant.now());
        repo.save(a);
    }
}
