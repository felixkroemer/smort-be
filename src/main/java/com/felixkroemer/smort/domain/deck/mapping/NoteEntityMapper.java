package com.felixkroemer.smort.domain.deck.mapping;

import com.felixkroemer.smort.domain.common.NoteSchema;
import com.felixkroemer.smort.domain.deck.Note;
import com.felixkroemer.smort.infrastructure.dynamodb.deck.NoteEntity;
import com.felixkroemer.smort.infrastructure.dynamodb.keys.partition.DeckKeys;
import com.felixkroemer.smort.infrastructure.dynamodb.keys.partition.NotePartitionKeys;
import com.felixkroemer.smort.infrastructure.dynamodb.keys.sort.NoteSortKeys;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface NoteEntityMapper {

  Note toNote(NoteEntity entity);

  @Mapping(target = "id", source = "noteId")
  @Mapping(target = "deckId", source = "deckId")
  @Mapping(target = "front", source = "noteSchema.front")
  @Mapping(target = "back", source = "noteSchema.back")
  @Mapping(
      target = "lastFormattedAt",
      source = "noteSchema",
      qualifiedByName = "newLastFormattedAt")
  @Mapping(target = "content", ignore = true)
  @Mapping(target = "pk", source = "deckId", qualifiedByName = "notePk")  
  @Mapping(target = "sk", source = "noteId", qualifiedByName = "noteSk")
  @Mapping(target = "userId", source = "userId")
  @Mapping(target = "userNoteIndexGsiPk", source = "userId", qualifiedByName = "userNoteIndexGsiPk")
  @Mapping(target = "userNoteIndexGsiSk", source = "noteId", qualifiedByName = "userNoteIndexGsiSk")
  NoteEntity toNoteEntity(UUID deckId, UUID noteId, NoteSchema noteSchema, String userId);

  @Named("notePk")
  default String toNotePk(UUID deckId) {
    return DeckKeys.deckPk(deckId);
  }

  @Named("noteSk")
  default String toNoteSk(UUID noteId) {
    return NoteSortKeys.noteSk(noteId);
  }

  @Named("userNoteIndexGsiPk")
  default String toUserNoteIndexGsiPk(String userId) {
    return NotePartitionKeys.userNoteIndexGsiPk(userId);
  }

  @Named("userNoteIndexGsiSk")
  default String toUserNoteIndexGsiSk(UUID noteId) {
    return NoteSortKeys.noteSk(noteId);
  }

  @Named("newLastFormattedAt")
  default Optional<Instant> newLastFormattedAt(NoteSchema noteSchema) {
    return Optional.of(Instant.now());
  }
}
