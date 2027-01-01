package com.felixkroemer.smort.domain.deck;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public record Note(
    UUID id,
    UUID deckId,
    String userId,
    String front,
    String back,
    Optional<Instant> lastFormattedAt) {}
