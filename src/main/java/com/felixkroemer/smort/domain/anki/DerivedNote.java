package com.felixkroemer.smort.domain.anki;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public record DerivedNote(
    UUID analysisId,
    Long noteId,
    String front,
    String back,
    Optional<Instant> lastFormattedAt) {}
