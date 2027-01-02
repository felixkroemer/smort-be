package com.felixkroemer.smort.domain.chat;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

public record ChatMessage(
    String entityId,
    ChatMessageType type,
    ChatActor actor,
    Optional<String> message,
    Optional<String> callId,
    Optional<String> toolName,
    Map<String, String> arguments,
    String responseId,
    Optional<String> previousResponseId,
    Instant createdAt) {}
