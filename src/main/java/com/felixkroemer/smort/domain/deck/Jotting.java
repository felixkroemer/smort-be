package com.felixkroemer.smort.domain.deck;

import java.util.UUID;

public record Jotting(UUID id, UUID deckId, String title, String description) {}
