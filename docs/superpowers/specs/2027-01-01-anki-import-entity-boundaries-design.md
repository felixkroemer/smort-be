# Phase 2 — Read-Only Anki Import Types and Infrastructure Leak Cleanup

Date: 2027-01-01

## Overview

Continue the hexagonal boundary work by removing the remaining infrastructure
types from controller/application-facing service signatures and mappers. The
read-only Anki import types (`AnkiDeckEntity`, `AnkiNoteTypeEntity`) get domain
models and entity→domain mappers, services return domain objects, and the
remaining infrastructure leaks (`BulkFormatStatus`, `DeckKeys`, `AnalysisKeys`,
`AnkiNoteEntity` in a public service signature) are removed from the
application boundary.

Services still load anki entities through repositories for internal use (for
example `AnkiNoteEntity` inside `AnkiNoteService`). Repositories remain
entity-based.

## Scope

### New domain models

Immutable records in `domain/anki`:

- `AnkiDeck(Long id, String name)`
- `AnkiNoteType(Long id, String name, List<String> fields)`

`AnkiDeck` is intentionally minimal (id and name only). Card count is not part
of the domain model; `AnalysisImportService.setDeck` keeps an internal entity
lookup to read `deck.getCards().size()`. No `AnkiCard` domain model is added;
`AnkiCardEntity` does not leak into domain/application signatures today.

### MapStruct mappers

In `domain/anki/mapping/`, using
`@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)`:

- `AnkiDeckEntityMapper`:
  - `AnkiDeck toAnkiDeck(AnkiDeckEntity entity)`
  - `List<AnkiDeck> toAnkiDecks(List<AnkiDeckEntity> entities)`
- `AnkiNoteTypeEntityMapper`:
  - `AnkiNoteType toAnkiNoteType(AnkiNoteTypeEntity entity)`

### Service boundary

- `AnalysisImportService`:
  - `getDecks(UUID analysisId)` returns `List<AnkiDeck>` by mapping repository
    entities.
  - `setDeck` uses a private/internal entity lookup (repository query filtered
    by deck id) to obtain the entity for `deck.getName()` and
    `deck.getCards().size()`.
- `AnkiNoteTypeService`:
  - cache type becomes `Cache<UUID, Map<Long, AnkiNoteType>>`.
  - `getNoteTypesByAnalysisId(UUID)` returns `Map<Long, AnkiNoteType>`.
  - `getNoteTypes(UUID)` returns `List<AnkiNoteType>`.
  - `getContent(UUID analysisId, Long noteTypeId, List<String> flds)` replaces
    the `AnkiNoteEntity` parameter.
- `AnkiNoteService`:
  - calls `noteTypeService.getContent(analysisId, note.getNoteTypeId(),
    note.getFlds())` in `getNote` and `getNotes`.
  - add `getChat(UUID analysisId, Long noteId)` returning `List<ChatMessage>`,
    wrapping `chatOrchestrationService.getChat(AnalysisKeys.analysisPk(analysisId), noteId)`.
- `NoteService`:
  - add `getChat(UUID deckId, UUID noteId)` returning `List<ChatMessage>`,
    wrapping `chatOrchestrationService.getChat(DeckKeys.deckPk(deckId), noteId)`.
- `DeckImportService`:
  - `toNoteEntity` takes `Map<Long, AnkiNoteType>`; uses `noteType.name()`.

### Move `BulkFormatStatus` to domain

Move `infrastructure/dynamodb/BulkFormatStatus.java` to
`domain/common/BulkFormatStatus.java` unchanged (same enum constants, same
serialized names), delete the infrastructure file, and update imports in:

- `domain/common/BulkFormat.java`
- `domain/common/BulkFormatEngine.java`
- `domain/anki/AnalysisBulkFormatService.java`
- `domain/deck/DeckBulkFormatService.java`
- `domain/deck/DeckImportService.java`
- `infrastructure/dynamodb/BulkFormatEntity.java`
- `infrastructure/dynamodb/BulkFormatRepository.java`
- `infrastructure/dynamodb/anki/AnalysisBulkFormatEntity.java`
- `infrastructure/dynamodb/deck/DeckBulkFormatEntity.java`
- `application/anki/mapping/BulkFormatRestMapper.java` (keeps the
  `default String map(BulkFormatStatus)` method)

DynamoDB serialization is unchanged because the enum values and names do not
change.

### Application layer

- `AnkiNoteRestMapper`: `AnkiDeckEntity` → `AnkiDeck` for deck response
  mappings; keep `Optional<Instant>` converter.
- `AnalysisController`:
  - `getNoteTypes` maps `AnkiNoteType` accessors (`name()`, `fields()`).
  - `getChat` calls `ankiNoteService.getChat(analysisId, noteId)`.
  - remove `AnkiNoteTypeEntity`, `AnalysisKeys`, and
    `chatOrchestrationService` references.
- `DeckController`:
  - `getChat` calls `noteService.getChat(deckId, noteId)`.
  - remove `DeckKeys` and `chatOrchestrationService` references.

REST endpoint paths, request/response DTO fields, and JSON wire shapes stay
unchanged.

### Out of scope

- `AnkiCard` domain model and card-level data
- Moving `AnalysisStatus` or `DeckStatus` to domain
- Moving key builders out of infrastructure; only controller usage is removed
- Repository ports and domain→entity write mappings
- Note count semantics (`cards.size()` stays as-is)
- New tests unless explicitly requested (per AGENTS.md)
- Compilation/test execution (per AGENTS.md; human verifies later)

## Data flow

Controller → service returns domain object (`AnkiDeck`, `AnkiNoteType`,
`ChatMessage`) → REST mapper → DTO → JSON. Internal entity access stays inside
domain services and infrastructure repositories.

## Error handling

No behavior changes. Existing `NotFoundException` / `SmortException` checks and
messages stay as they are.

## Testing and compilation

No new tests unless explicitly requested (per AGENTS.md). Compilation and tests
are skipped during implementation per AGENTS.md and verified later by the
human.

## Files touched

- New domain models:
  - `domain/anki/AnkiDeck.java`
  - `domain/anki/AnkiNoteType.java`
  - `domain/common/BulkFormatStatus.java` (moved from infrastructure)
- Deleted:
  - `infrastructure/dynamodb/BulkFormatStatus.java`
- New mappers:
  - `domain/anki/mapping/AnkiDeckEntityMapper.java`
  - `domain/anki/mapping/AnkiNoteTypeEntityMapper.java`
- Modified services / domain:
  - `domain/anki/AnalysisImportService.java`
  - `domain/anki/AnkiNoteTypeService.java`
  - `domain/anki/AnkiNoteService.java`
  - `domain/anki/AnalysisBulkFormatService.java`
  - `domain/deck/DeckImportService.java`
  - `domain/deck/DeckBulkFormatService.java`
  - `domain/deck/NoteService.java`
  - `domain/common/BulkFormat.java`
  - `domain/common/BulkFormatEngine.java`
- Modified infrastructure:
  - `infrastructure/dynamodb/BulkFormatEntity.java`
  - `infrastructure/dynamodb/BulkFormatRepository.java`
  - `infrastructure/dynamodb/anki/AnalysisBulkFormatEntity.java`
  - `infrastructure/dynamodb/deck/DeckBulkFormatEntity.java`
- Modified application:
  - `application/anki/mapping/AnkiNoteRestMapper.java`
  - `application/anki/mapping/BulkFormatRestMapper.java`
  - `application/anki/AnalysisController.java`
  - `application/deck/DeckController.java`
