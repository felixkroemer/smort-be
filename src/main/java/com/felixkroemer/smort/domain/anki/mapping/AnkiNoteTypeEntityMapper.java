package com.felixkroemer.smort.domain.anki.mapping;

import com.felixkroemer.smort.domain.anki.AnkiNoteType;
import com.felixkroemer.smort.infrastructure.sqlite.anki.AnkiNoteTypeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AnkiNoteTypeEntityMapper {

  AnkiNoteType toAnkiNoteType(AnkiNoteTypeEntity entity);
}
