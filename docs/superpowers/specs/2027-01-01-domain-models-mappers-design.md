# Phase 1 — Missing Domain Models and Service Return Boundary

Date: 2027-01-01

## Overview

First step toward a hexagonal architecture: introduce the missing persisted
domain models, add entity→domain MapStruct mappers following existing mapper
conventions, and migrate domain services to return domain objects instead of
infrastructure entities. Application REST mappers and controllers then map
from domain objects to DTOs only.

Repositories remain entity-based in this phase. Services still load and mutate
entities internally for write paths; only their public return values move to
the domain boundary. Repository ports and domain→entity write mappings are
deferred to Phase 3.

## Scope

### New domain models

Immutable records (matching existing value objects such as `DeckSettings`,
`DraftNote`, and `FormattingTemplate`):

- `domain.deck.Note`:
  `UUID id, UUID deckId, String userId, String front, String back, Optional<Instant> lastFormattedAt`
- `domain.anki.DerivedNote`:
  `UUID analysisId, Long noteId, String front, String back, Optional<Instant> lastFormattedAt`
- `domain.deck.Jotting`:
  `UUID id, UUID deckId, String title, String description`
- `domain.chat.ChatMessage`:
  `String entityId, ChatMessageType type, Optional<String> response, Optional<String> message, Optional<String> callId, Optional<String> toolName, Map<String, String> arguments, boolean userInitiated, String responseId, Optional<String> previousResponseId, Instant createdAt`

Move `ChatMessageType` from `infrastructure.dynamodb.chat` to
`domain.chat` unchanged (`TEXT`, `TOOL_CALL`). Update entity imports and
`UserActionContextService` to use the domain enum. The enum's serialized name
and DynamoDB values do not change.

### MapStruct mappers

All mappers use `@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)`
and live under `domain/<area>/mapping/`, matching existing conventions.

- Extend `NoteEntityMapper`: add `Note toNote(NoteEntity entity)`
- Extend `DerivedNoteEntityMapper`: add
  `DerivedNote toDerivedNote(UUID analysisId, DerivedNoteEntity entity)`
- Add `JottingEntityMapper`: `Jotting toJotting(JottingEntity entity)`
- Add `domain/chat/mapping/ChatMessageEntityMapper`:
  `ChatMessage toChatMessage(ChatMessageEntity entity)`

Existing entity/domain write mappers (`NoteEntityMapper.toNoteEntity`,
`DerivedNoteEntityMapper.toDerivedNoteEntity`) stay as they are. No new
domain→entity mappings in this phase.

### Service return boundary

Public methods called by controllers, or by other services as domain inputs,
return domain objects. Internal write paths keep using entities through
private/package-private helpers and existing repositories.

- `JottingService`:
  - `create`, `getJotting`, `update` return `Jotting`
  - `getJottings` returns `List<Jotting>`
  - internal `getJottingEntity` helper for update/delete lookup
- `NoteService`:
  - `getNote` returns `Note`; `getNotes` / `getAllNotes` return `List<Note>`
  - `updateNote` returns `Note`
  - `formatNote` / `chat` return `List<ChatMessage>`
  - private `getNoteEntity` helper for format/update/chat/delete internals
  - `moveNotes` / `deleteNotes` / `deleteNote` keep entity internals
- `AnkiNoteService`:
  - `getDerivedNote` returns `Optional<DerivedNote>`
  - `getDerivedNotes` returns `List<DerivedNote>`
  - `getDerivedNoteToGuidMapping` takes `List<DerivedNote>` and returns
    `Map<DerivedNote, String>`
  - `updateNote` returns `DerivedNote`
  - `formatNote` / `chat` return `List<ChatMessage>`
  - private `getDerivedNoteEntity` helper for tool handlers and internals
- `DeckService`:
  - `getDraftNote` returns `DraftNote`
  - `chat`, `getChat`, `storeDraftNote` return `List<ChatMessage>`
  - private `getDraftNoteEntity` helper for draft-note storage
- `ChatOrchestrationService`:
  - `getChat`, `formatNote`, `storeNote`, `noteChat`, `deckChat` return
    `List<ChatMessage>`
  - keeps entity construction/transactions internally and maps the returned
    entities through `ChatMessageEntityMapper`

Domain services that previously consumed entity-returning methods internally:

- `DeckImportService` injects `DerivedNoteRepository` and loads derived-note
  entities via `findDerivedNotesByAnalysisId` instead of calling
  `ankiNoteService.getDerivedNotes`.
- `AnalysisBulkFormatService` already has `DerivedNoteRepository`; use it
  directly for derived-note entities in `computeNotesToProcess`.

`DeckService.getMeta` / `AnalysisService.getMeta` remain internal entity
helpers for now (package-private where callers are in the same package) and
are addressed by Phase 3.

### Application layer

REST mappers change their source types from infrastructure entities to domain
objects; response shapes and JSON output stay unchanged:

- `NoteRestMapper`: `NoteEntity` → `Note` (keep `Optional<Instant>` converter)
- `DraftNoteRestMapper`: `DraftNoteEntity` → `DraftNote`
- `JottingRestMapper`: `JottingEntity` → `Jotting`
- `ChatMessageRestMapper`: `ChatMessageEntity` → `ChatMessage`
- `AnkiNoteRestMapper`: `DerivedNoteEntity` → `DerivedNote` for derived-note
  responses (keep `noteId` → `id` mapping and `Optional<Instant>` converter)

Controllers adapt to record accessors (`front()`, `back()`, etc.), notably
`AnalysisController.createDerivedNotesExport` which uses `derivedNote.back()`.

### Out of scope

- Read-only Anki import types (`AnkiDeckEntity`, `AnkiNoteTypeEntity`) and
  their REST mappers/controllers
- Repository interfaces/ports and moving mapping into repositories
- Domain↔entity reverse mappings for writes
- Moving `DeckStatus`, `AnalysisStatus`, `BulkFormatStatus` to domain
- Unifying `DeckSettings`/`AnalysisSettings`
- DTO/serialization conventions and Jackson configuration
- Hardcoded `"default"` user centralization
- API behavior, endpoint signatures, and wire format changes

## Data flow

Controller → service returns domain object → REST mapper → DTO → JSON.
For writes, service still loads/mutates infrastructure entities and executes
existing repository transactions; it maps the resulting entity to a domain
object before returning.

## Error handling

No behavior changes. Existing `NotFoundException` / `SmortException` checks
stay in services.

## Testing and compilation

No new tests unless explicitly requested (per AGENTS.md). Compilation is
skipped during implementation per AGENTS.md and verified later by the human.

## Files touched

- New domain models:
  - `domain/deck/Note.java`
  - `domain/deck/Jotting.java`
  - `domain/anki/DerivedNote.java`
  - `domain/chat/ChatMessage.java`
  - `domain/chat/ChatMessageType.java` (moved from infrastructure)
- New mappers:
  - `domain/deck/mapping/JottingEntityMapper.java`
  - `domain/chat/mapping/ChatMessageEntityMapper.java`
- Modified mappers:
  - `domain/deck/mapping/NoteEntityMapper.java`
  - `domain/anki/mapping/DerivedNoteEntityMapper.java`
  - `application/anki/mapping/AnkiNoteRestMapper.java`
  - `application/chat/mapping/ChatMessageRestMapper.java`
  - `application/deck/mapping/DraftNoteRestMapper.java`
  - `application/deck/mapping/JottingRestMapper.java`
  - `application/deck/mapping/NoteRestMapper.java`
- Modified services:
  - `domain/deck/JottingService.java`
  - `domain/deck/NoteService.java`
  - `domain/deck/DeckService.java`
  - `domain/deck/DeckImportService.java`
  - `domain/anki/AnkiNoteService.java`
  - `domain/anki/AnalysisBulkFormatService.java`
  - `domain/chat/orchestration/ChatOrchestrationService.java`
  - `domain/chat/orchestration/UserActionContextService.java`
- Modified controllers:
  - `application/anki/AnalysisController.java`
  - `application/deck/DeckController.java` (only if accessor/mapping changes require it)
- Modified infrastructure chat entities:
  - `infrastructure/dynamodb/chat/AbstractChatMessageEntity.java`
  - `infrastructure/dynamodb/chat/ChatMessageEntity.java`
  - delete `infrastructure/dynamodb/chat/ChatMessageType.java`
