package com.felixkroemer.smort.application.chat.dto;

import com.felixkroemer.smort.domain.chat.ChatActor;
import com.felixkroemer.smort.domain.chat.ChatMessageType;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

public record ChatMessageResponse(
    ChatMessageType type,
    ChatActor actor,
    Optional<String> message,
    Optional<String> toolName,
    Instant createdAt,
    Map<String, String> arguments) {}
