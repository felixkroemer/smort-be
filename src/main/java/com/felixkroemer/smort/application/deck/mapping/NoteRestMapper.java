package com.felixkroemer.smort.application.deck.mapping;

import com.felixkroemer.smort.application.deck.dto.NoteResponse;
import com.felixkroemer.smort.domain.deck.Note;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NoteRestMapper {

  NoteResponse toNoteResponse(Note note);

  List<NoteResponse> toNoteResponse(List<Note> notes);

  default Instant map(Optional<Instant> value) {
    return value.orElse(null);
  }
}
