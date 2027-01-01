package com.felixkroemer.smort.domain.anki;

import java.util.List;

public record AnkiNoteType(Long id, String name, List<String> fields) {}
