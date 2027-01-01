package com.felixkroemer.smort.application.anki.mapping;

import com.felixkroemer.smort.application.anki.dto.AnkiDeckResponse;
import com.felixkroemer.smort.application.anki.dto.AnkiNoteResponse;
import com.felixkroemer.smort.application.anki.dto.DerivedNoteResponse;
import com.felixkroemer.smort.domain.anki.AnkiDeck;
import com.felixkroemer.smort.domain.anki.AnkiNote;
import com.felixkroemer.smort.domain.anki.DerivedNote;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AnkiNoteRestMapper {

  List<DerivedNoteResponse> toDerivedNoteResponse(List<DerivedNote> derivedNotes);

  @Mapping(source = "noteId", target = "id")
  DerivedNoteResponse toDerivedNoteResponse(DerivedNote derivedNote);

  List<AnkiNoteResponse> toAnkiNoteResponse(List<AnkiNote> entity);

  @Mapping(source = "content", target = "flds")
  AnkiNoteResponse toAnkiNoteResponse(AnkiNote entity);

  List<AnkiDeckResponse> toAnkiDeckResponse(List<AnkiDeck> decks);

  AnkiDeckResponse toAnkiDeckResponse(AnkiDeck deck);

  default Instant map(Optional<Instant> value) {
    return value.orElse(null);
  }
}
