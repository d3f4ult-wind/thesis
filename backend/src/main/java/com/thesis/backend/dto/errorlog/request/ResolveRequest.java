package com.thesis.backend.dto.errorlog.request;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

// Tách từ ErrorLogController của dự án gốc (REFACTOR.md R02).
/** Body của POST .../resolve. resolved = null coi như true. */
public record ResolveRequest(Boolean resolved) {
}
