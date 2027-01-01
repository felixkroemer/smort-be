package com.felixkroemer.smort.domain.chat;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

public record ChatMessage(
    String entityId,
    ChatMessageType type,
    Optional<String> response,
    Optional<String> message,
    Optional<String> callId,
    Optional<String> toolName,
    Map<String, String> arguments,
    boolean userInitiated,
    String responseId,
    Optional<String> previousResponseId,
    Instant createdAt) {}
