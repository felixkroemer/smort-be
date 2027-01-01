# Phase 1 Domain Models and Mappers Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the missing persisted domain models and entity→domain MapStruct mappers, then migrate service return values, REST mappers, and controllers to use domain objects instead of infrastructure entities.

**Architecture:** Services still load and mutate infrastructure entities internally and keep existing DynamoDB transaction logic. Public service methods map results through MapStruct entity→domain mappers and return domain objects; application REST mappers map domain objects to DTOs. Repositories remain entity-based until Phase 3.

**Tech Stack:** Java 25, Spring Boot 4, Lombok, MapStruct 1.6.3, AWS SDK DynamoDB enhanced client, JPA/SQLite.

## Global Constraints

- Follow existing mapper convention: `@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)` in `domain/<area>/mapping/` (and `domain/chat/mapping/` for chat).
- Do not add tests unless explicitly requested (per AGENTS.md).
- Do NOT run or debug compilation/tests (`./mvnw compile`, `./mvnw test`, etc.); human verifies compilation later (per AGENTS.md).
- Do not change REST endpoint paths, request/response field names, or JSON wire shape.
- Never commit `.idea/`.
- Commit each task separately on `feat/domain-models-and-mappers`.

---

### Task 1: Add domain models and move `ChatMessageType`

**Files:**
- Create: `src/main/java/com/felixkroemer/smort/domain/deck/Note.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/deck/Jotting.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/anki/DerivedNote.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/chat/ChatMessage.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/chat/ChatMessageType.java`
- Delete: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/chat/ChatMessageType.java`
- Modify: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/chat/AbstractChatMessageEntity.java`
- Modify: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/chat/ChatMessageEntity.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/chat/orchestration/UserActionContextService.java`

**Interfaces:**
- Produces:
  - `record Note(UUID id, UUID deckId, String userId, String front, String back, Optional<Instant> lastFormattedAt)`
  - `record Jotting(UUID id, UUID deckId, String title, String description)`
  - `record DerivedNote(UUID analysisId, Long noteId, String front, String back, Optional<Instant> lastFormattedAt)`
  - `record ChatMessage(String entityId, ChatMessageType type, Optional<String> response, Optional<String> message, Optional<String> callId, Optional<String> toolName, Map<String, String> arguments, boolean userInitiated, String responseId, Optional<String> previousResponseId, Instant createdAt)`
  - `enum ChatMessageType { TEXT, TOOL_CALL }` in `domain.chat`

- [ ] **Step 1: Create `Note.java`**

```java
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
```

- [ ] **Step 2: Create `Jotting.java`**

```java
package com.felixkroemer.smort.domain.deck;

import java.util.UUID;

public record Jotting(UUID id, UUID deckId, String title, String description) {}
```

- [ ] **Step 3: Create `DerivedNote.java`**

```java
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
```

- [ ] **Step 4: Create `ChatMessageType.java` in domain.chat and delete the infrastructure enum**

`src/main/java/com/felixkroemer/smort/domain/chat/ChatMessageType.java`:

```java
package com.felixkroemer.smort.domain.chat;

public enum ChatMessageType {
  TEXT,
  TOOL_CALL
}
```

Delete `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/chat/ChatMessageType.java`.

- [ ] **Step 5: Create `ChatMessage.java`**

```java
package com.felixkroemer.smort.domain.chat;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

public record ChatMessage(
    String entityId,
    ChatMessageType type,
    Optional<String> response,
    Optional<String> message,
    Optional<String> callId,
    Optional<String> toolName,
    Map<String, String> arguments,
    boolean userInitiated,
    String responseId,
    Optional<String> previousResponseId,
    Instant createdAt) {}
```

- [ ] **Step 6: Update imports for moved `ChatMessageType`**

In `AbstractChatMessageEntity.java`, add:

```java
import com.felixkroemer.smort.domain.chat.ChatMessageType;
```

In `ChatMessageEntity.java`, add:

```java
import com.felixkroemer.smort.domain.chat.ChatMessageType;
```

In `UserActionContextService.java`, replace:

```java
import com.felixkroemer.smort.infrastructure.dynamodb.chat.ChatMessageType;
```

with:

```java
import com.felixkroemer.smort.domain.chat.ChatMessageType;
```

- [ ] **Step 7: Review and commit**

Run: `git diff --stat` and inspect changed files. Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/deck/Note.java \
  src/main/java/com/felixkroemer/smort/domain/deck/Jotting.java \
  src/main/java/com/felixkroemer/smort/domain/anki/DerivedNote.java \
  src/main/java/com/felixkroemer/smort/domain/chat/ChatMessage.java \
  src/main/java/com/felixkroemer/smort/domain/chat/ChatMessageType.java \
  src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/chat/AbstractChatMessageEntity.java \
  src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/chat/ChatMessageEntity.java \
  src/main/java/com/felixkroemer/smort/domain/chat/orchestration/UserActionContextService.java
git rm src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/chat/ChatMessageType.java
git commit -m "feat(domain): add missing domain models and move ChatMessageType"
```

---

### Task 2: Add entity→domain MapStruct mappers

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/mapping/NoteEntityMapper.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/mapping/DerivedNoteEntityMapper.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/deck/mapping/JottingEntityMapper.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/chat/mapping/ChatMessageEntityMapper.java`

**Interfaces:**
- Consumes: Task 1 domain records and moved `ChatMessageType`.
- Produces:
  - `NoteEntityMapper.toNote(NoteEntity) -> Note`
  - `DerivedNoteEntityMapper.toDerivedNote(UUID analysisId, DerivedNoteEntity) -> DerivedNote`
  - `JottingEntityMapper.toJotting(JottingEntity) -> Jotting`
  - `ChatMessageEntityMapper.toChatMessage(ChatMessageEntity) -> ChatMessage`

- [ ] **Step 1: Extend `NoteEntityMapper`**

Add imports:

```java
import com.felixkroemer.smort.domain.deck.Note;
```

Add method inside the interface:

```java
  Note toNote(NoteEntity entity);
```

Keep all existing `toNoteEntity` mappings unchanged.

- [ ] **Step 2: Extend `DerivedNoteEntityMapper`**

Add imports:

```java
import com.felixkroemer.smort.domain.anki.DerivedNote;
```

Add method inside the interface:

```java
  @Mapping(target = "analysisId", source = "analysisId")
  DerivedNote toDerivedNote(UUID analysisId, DerivedNoteEntity entity);
```

Keep all existing `toDerivedNoteEntity` mappings unchanged.

- [ ] **Step 3: Create `JottingEntityMapper`**

`src/main/java/com/felixkroemer/smort/domain/deck/mapping/JottingEntityMapper.java`:

```java
package com.felixkroemer.smort.domain.deck.mapping;

import com.felixkroemer.smort.domain.deck.Jotting;
import com.felixkroemer.smort.infrastructure.dynamodb.deck.JottingEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface JottingEntityMapper {

  Jotting toJotting(JottingEntity entity);
}
```

- [ ] **Step 4: Create `ChatMessageEntityMapper`**

`src/main/java/com/felixkroemer/smort/domain/chat/mapping/ChatMessageEntityMapper.java`:

```java
package com.felixkroemer.smort.domain.chat.mapping;

import com.felixkroemer.smort.domain.chat.ChatMessage;
import com.felixkroemer.smort.infrastructure.dynamodb.chat.ChatMessageEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ChatMessageEntityMapper {

  ChatMessage toChatMessage(ChatMessageEntity entity);
}
```

- [ ] **Step 5: Review and commit**

Inspect mapper mappings. Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/deck/mapping/NoteEntityMapper.java \
  src/main/java/com/felixkroemer/smort/domain/anki/mapping/DerivedNoteEntityMapper.java \
  src/main/java/com/felixkroemer/smort/domain/deck/mapping/JottingEntityMapper.java \
  src/main/java/com/felixkroemer/smort/domain/chat/mapping/ChatMessageEntityMapper.java
git commit -m "feat(domain): add entity-to-domain mappers for missing models"
```

---

### Task 3: Migrate chat orchestration and chat REST mapping to domain

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/chat/orchestration/ChatOrchestrationService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/chat/mapping/ChatMessageRestMapper.java`

**Interfaces:**
- Consumes: `ChatMessage`, `ChatMessageEntityMapper`.
- Produces:
  - `ChatOrchestrationService.getChat(String pk, T entityId) -> List<ChatMessage>`
  - `ChatOrchestrationService.formatNote(String pk, T entityId, String front, String back, String formattingInstructions, Map<...> toolHandlers) -> List<ChatMessage>`
  - `ChatOrchestrationService.formatNote(String pk, T entityId, Map<String, String> content, String formattingInstructions, Map<...> toolHandlers) -> List<ChatMessage>`
  - `ChatOrchestrationService.storeNote(String pk, T entityId, String front, String back, Map<...> toolHandlers) -> List<ChatMessage>`
  - `ChatOrchestrationService.noteChat(String pk, NoteChatContext<?> ctx, String message, String formattingInstructions, Map<...> toolHandlers) -> List<ChatMessage>`
  - `ChatOrchestrationService.deckChat(String pk, DeckChatContext ctx, String message, String formattingInstructions, Map<...> toolHandlers) -> List<ChatMessage>`
  - `ChatMessageRestMapper.toChatMessageResponse(List<ChatMessage>)` and `toChatMessageResponse(ChatMessage)`

- [ ] **Step 1: Update `ChatOrchestrationService` imports and field**

Add imports:

```java
import com.felixkroemer.smort.domain.chat.ChatMessage;
import com.felixkroemer.smort.domain.chat.mapping.ChatMessageEntityMapper;
```

Add field:

```java
  private final ChatMessageEntityMapper chatMessageEntityMapper;
```

- [ ] **Step 2: Change public return types and map results**

Change `getChat`:

```java
  public <T> List<ChatMessage> getChat(String pk, T entityId) {
    return chatRepository.findAll(pk, entityId).stream()
        .map(chatMessageEntityMapper::toChatMessage)
        .toList();
  }
```

Change both `formatNote` method return types to `List<ChatMessage>`; method bodies keep entity logic, but final return becomes:

```java
    return List.of(chatMessageEntityMapper.toChatMessage(formatChatMessageEntity));
```

Change `storeNote` return type to `List<ChatMessage>` and final return:

```java
    return List.of(chatMessageEntityMapper.toChatMessage(storeNoteChatMessageEntity));
```

Change `noteChat` return type to `List<ChatMessage>` and wrap the switch result:

```java
    var chatMessages =
        switch (chatMessage) {
          case TextChatResponse r ->
              handleChatMessageTextResponse(pk, ctx.noteId(), message, r, latestChatMessageResponseId);
          case StoreNoteToolChatResponse r ->
              handleStoreNoteToolResponse(
                  pk, ctx.noteId(), message, r, latestChatMessageResponseId, toolHandlers);
          default -> throw new SmortException("Unexpected message type received");
        };
    return chatMessages.stream().map(chatMessageEntityMapper::toChatMessage).toList();
```

Change `deckChat` return type to `List<ChatMessage>` and wrap the switch result:

```java
    var chatMessages =
        switch (chatMessage) {
          case TextChatResponse r ->
              handleChatMessageTextResponse(pk, ctx.deckId(), message, r, latestChatMessageResponseId);
          case DraftNoteToolChatResponse r ->
              handleDraftNoteToolResponse(
                  pk, ctx.deckId(), r, latestChatMessageResponseId, toolHandlers);
          default -> throw new SmortException("Unexpected message type received");
        };
    return chatMessages.stream().map(chatMessageEntityMapper::toChatMessage).toList();
```

Keep all private `handle*` methods and entity/transaction logic unchanged.

- [ ] **Step 3: Update `ChatMessageRestMapper` to use domain `ChatMessage`**

Replace the entity import:

```java
import com.felixkroemer.smort.infrastructure.dynamodb.chat.ChatMessageEntity;
```

with:

```java
import com.felixkroemer.smort.domain.chat.ChatMessage;
```

Replace method signatures with:

```java
  List<ChatMessageResponse> toChatMessageResponse(List<ChatMessage> chatMessages);

  ChatMessageResponse toChatMessageResponse(ChatMessage chatMessage);
```

- [ ] **Step 4: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/chat/orchestration/ChatOrchestrationService.java \
  src/main/java/com/felixkroemer/smort/application/chat/mapping/ChatMessageRestMapper.java
git commit -m "refactor(chat): return domain chat messages from orchestration"
```

---

### Task 4: Migrate jotting service and REST mapping to domain

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/JottingService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/deck/mapping/JottingRestMapper.java`

**Interfaces:**
- Consumes: `Jotting`, `JottingEntityMapper`.
- Produces:
  - `JottingService.create(UUID, String, String) -> Jotting`
  - `JottingService.getJottings(UUID) -> List<Jotting>`
  - `JottingService.getJotting(UUID, UUID) -> Jotting`
  - `JottingService.update(UUID, UUID, String, String) -> Jotting`
  - `JottingRestMapper.toJottingResponse(...)` from `Jotting`

- [ ] **Step 1: Update `JottingService`**

Add imports:

```java
import com.felixkroemer.smort.domain.deck.mapping.JottingEntityMapper;
```

Add field:

```java
  private final JottingEntityMapper jottingEntityMapper;
```

Change public methods:

```java
  public Jotting create(UUID deckId, String title, String description) {
    deckService.getMeta(deckId);
    var jotting = new JottingEntity(deckId, UUID.randomUUID(), title, description);
    jottingRepository.save(jotting);
    return jottingEntityMapper.toJotting(jotting);
  }

  public List<Jotting> getJottings(UUID deckId) {
    return jottingRepository.findJottingsByDeckId(deckId).stream()
        .map(jottingEntityMapper::toJotting)
        .toList();
  }

  public Jotting getJotting(UUID deckId, UUID jottingId) {
    return jottingEntityMapper.toJotting(getJottingEntity(deckId, jottingId));
  }

  private JottingEntity getJottingEntity(UUID deckId, UUID jottingId) {
    return jottingRepository
        .findJotting(deckId, jottingId)
        .orElseThrow(
            () ->
                new NotFoundException(
                    "Could not find jotting. deckId={}, jottingId={}", deckId, jottingId));
  }

  public Jotting update(UUID deckId, UUID jottingId, String title, String description) {
    var jotting = getJottingEntity(deckId, jottingId);
    if (title != null) jotting.setTitle(title);
    if (description != null) jotting.setDescription(description);
    jottingRepository.save(jotting);
    return jottingEntityMapper.toJotting(jotting);
  }
```

Keep `delete` unchanged.

- [ ] **Step 2: Update `JottingRestMapper`**

Replace import:

```java
import com.felixkroemer.smort.infrastructure.dynamodb.deck.JottingEntity;
```

with:

```java
import com.felixkroemer.smort.domain.deck.Jotting;
```

Change method signatures:

```java
  JottingResponse toJottingResponse(Jotting jotting);

  List<JottingResponse> toJottingResponse(List<Jotting> jottings);
```

- [ ] **Step 3: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/deck/JottingService.java \
  src/main/java/com/felixkroemer/smort/application/deck/mapping/JottingRestMapper.java
git commit -m "refactor(deck): return domain jottings from JottingService"
```

---

### Task 5: Migrate deck notes to domain

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/NoteService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/deck/mapping/NoteRestMapper.java`

**Interfaces:**
- Consumes: `Note`, `ChatMessage`, `NoteEntityMapper.toNote`.
- Produces:
  - `NoteService.getNote(UUID, UUID) -> Note`
  - `NoteService.getNotes(UUID) -> List<Note>`
  - `NoteService.getAllNotes() -> List<Note>`
  - `NoteService.updateNote(UUID, UUID, String, String) -> Note`
  - `NoteService.formatNote(UUID, UUID) -> List<ChatMessage>`
  - `NoteService.chat(UUID, UUID, String) -> List<ChatMessage>`
  - `NoteRestMapper.toNoteResponse(...)` from `Note`

- [ ] **Step 1: Update `NoteService` return types and helpers**

Replace `ChatMessageEntity` import with:

```java
import com.felixkroemer.smort.domain.chat.ChatMessage;
```

(`Note` is in the same `domain.deck` package, so it needs no import.)

Add private entity helper and make `getNote` map to domain:

```java
  public Note getNote(UUID deckId, UUID noteId) {
    return noteEntityMapper.toNote(getNoteEntity(deckId, noteId));
  }

  private NoteEntity getNoteEntity(UUID deckId, UUID noteId) {
    return deckRepository
        .findNoteByDeckIdAndNoteId(deckId, noteId)
        .orElseThrow(() -> new NotFoundException("Could not find note. id={}", noteId));
  }
```

Change `getNotes` and `getAllNotes` to map stream results:

```java
  public List<Note> getNotes(UUID deckId) {
    return deckRepository.findNotesByDeckId(deckId).stream()
        .map(noteEntityMapper::toNote)
        .toList();
  }

  public List<Note> getAllNotes() {
    var deckIds = deckService.getDecks().stream().map(Deck::getDeckId).collect(Collectors.toSet());
    return deckRepository.findNotesByUserId("default").stream()
        .filter(note -> deckIds.contains(note.getDeckId()))
        .map(noteEntityMapper::toNote)
        .toList();
  }
```

Change `formatNote` signature to `public List<ChatMessage> formatNote(...)`; use `getNoteEntity(deckId, noteId)` instead of `getNote`.

Change `updateNote`:

```java
  public Note updateNote(UUID deckId, UUID noteId, String front, String back) {
    var note = getNoteEntity(deckId, noteId);

    Map<Class<? extends ChatResponse>, ToolCallHandler> toolHandlers =
        Map.of(
            StoreNoteToolChatResponse.class,
            (tx, toolCall) -> {
              var m = (StoreNoteToolChatResponse) toolCall;
              note.setFront(m.front());
              note.setBack(m.back());
              deckRepository.saveNoteInTx(tx, note);
            });

    chatOrchestrationService.storeNote(
        DeckKeys.deckPk(deckId), noteId, front, back, toolHandlers);

    return noteEntityMapper.toNote(note);
  }
```

Change `chat` signature to `public List<ChatMessage> chat(...)`; use `getNoteEntity` and keep handler logic.

Keep `deleteNotes`, `deleteNote`, `moveNotes`, `clearChat` unchanged.

- [ ] **Step 2: Update `NoteRestMapper`**

Replace import:

```java
import com.felixkroemer.smort.infrastructure.dynamodb.deck.NoteEntity;
```

with:

```java
import com.felixkroemer.smort.domain.deck.Note;
```

Change methods:

```java
  NoteResponse toNoteResponse(Note note);

  List<NoteResponse> toNoteResponse(List<Note> notes);
```

Keep `default Instant map(Optional<Instant> value)`.

- [ ] **Step 3: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/deck/NoteService.java \
  src/main/java/com/felixkroemer/smort/application/deck/mapping/NoteRestMapper.java
git commit -m "refactor(deck): return domain notes from NoteService"
```

---

### Task 6: Migrate analysis derived notes and their consumers to domain

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteService.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/DeckImportService.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnalysisBulkFormatService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/anki/mapping/AnkiNoteRestMapper.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/anki/AnalysisController.java`

**Interfaces:**
- Consumes: `DerivedNote`, `ChatMessage`, `DerivedNoteEntityMapper.toDerivedNote`, `DerivedNoteRepository`.
- Produces:
  - `AnkiNoteService.getDerivedNote(UUID, Long) -> Optional<DerivedNote>`
  - `AnkiNoteService.getDerivedNotes(UUID) -> List<DerivedNote>`
  - `AnkiNoteService.getDerivedNoteToGuidMapping(UUID, List<DerivedNote>) -> Map<DerivedNote, String>`
  - `AnkiNoteService.updateNote(UUID, Long, String, String) -> DerivedNote`
  - `AnkiNoteService.formatNote(UUID, Long) -> List<ChatMessage>`
  - `AnkiNoteService.chat(UUID, Long, String) -> List<ChatMessage>`
  - `AnkiNoteRestMapper` derived-note methods take `DerivedNote`

- [ ] **Step 1: Update `AnkiNoteService`**

Replace `ChatMessageEntity` import with:

```java
import com.felixkroemer.smort.domain.chat.ChatMessage;
```

Add derived-note helper and public domain methods:

```java
  public Optional<DerivedNote> getDerivedNote(UUID analysisId, Long noteId) {
    return getDerivedNoteEntity(analysisId, noteId)
        .map(entity -> derivedNoteEntityMapper.toDerivedNote(analysisId, entity));
  }

  private Optional<DerivedNoteEntity> getDerivedNoteEntity(UUID analysisId, Long noteId) {
    return derivedNoteRepository.findDerivedNotedByAnalysisIdAndNoteId(analysisId, noteId);
  }

  public List<DerivedNote> getDerivedNotes(UUID analysisId) {
    return derivedNoteRepository.findDerivedNotesByAnalysisId(analysisId).stream()
        .map(entity -> derivedNoteEntityMapper.toDerivedNote(analysisId, entity))
        .toList();
  }

  public Map<DerivedNote, String> getDerivedNoteToGuidMapping(
      UUID analysisId, List<DerivedNote> derivedNotes) {
    var derivedNoteIds =
        derivedNotes.stream().map(DerivedNote::noteId).collect(Collectors.toSet());
    var guidByNoteId =
        ankiNoteRepository.findNotesByAnalysisIdAndNoteIdIn(analysisId, derivedNoteIds).stream()
            .collect(Collectors.toMap(AnkiNoteEntity::getId, AnkiNoteEntity::getGuid));

    return derivedNotes.stream()
        .collect(Collectors.toMap(Function.identity(), d -> guidByNoteId.get(d.noteId())));
  }
```

Update `getContent` to use entity helper:

```java
  public Map<String, String> getContent(UUID analysisId, Long noteId) {
    var note = getNote(analysisId, noteId);
    return getDerivedNoteEntity(analysisId, noteId)
        .map(DerivedNoteEntity::getContent)
        .orElseGet(note::getContent);
  }
```

Change `formatNote` return type to `List<ChatMessage>`. Inside its tool handler, replace `getDerivedNote(analysisId, noteId)` with `getDerivedNoteEntity(analysisId, noteId)`. Keep entity creation/save logic.

Change `updateNote` return type to `DerivedNote`:

```java
  public DerivedNote updateNote(UUID analysisId, Long noteId, String front, String back) {
    if (!ankiNoteRepository.noteExists(analysisId, noteId)) {
      throw new NotFoundException("Note not found. id={}", noteId);
    }

    var derivedNote =
        getDerivedNoteEntity(analysisId, noteId)
            .map(
                d -> {
                  d.setFront(front);
                  d.setBack(back);
                  return d;
                })
            .orElseGet(() -> new DerivedNoteEntity(analysisId, noteId, front, back));

    Map<Class<? extends ChatResponse>, ToolCallHandler> toolHandlers =
        Map.of(
            StoreNoteToolChatResponse.class,
            (tx, toolCall) -> derivedNoteRepository.saveInTx(tx, derivedNote));

    chatOrchestrationService.storeNote(
        AnalysisKeys.analysisPk(analysisId), noteId, front, back, toolHandlers);

    return derivedNoteEntityMapper.toDerivedNote(analysisId, derivedNote);
  }
```

Change `chat` return type to `List<ChatMessage>`; keep its handler logic unchanged (it maps via `derivedNoteEntityMapper.toDerivedNoteEntity`).

- [ ] **Step 2: Update internal entity consumers**

In `DeckImportService`:
- Add import:

```java
import com.felixkroemer.smort.infrastructure.dynamodb.anki.DerivedNoteRepository;
```

- Add field:

```java
  private final DerivedNoteRepository derivedNoteRepository;
```

- Replace:

```java
    var derivedNotes = ankiNoteService.getDerivedNotes(analysisId);
```

with:

```java
    var derivedNotes = derivedNoteRepository.findDerivedNotesByAnalysisId(analysisId);
```

In `AnalysisBulkFormatService.computeNotesToProcess`, replace:

```java
        ankiNoteService.getDerivedNotes(job.getAnalysisId()).stream()
```

with:

```java
        derivedNoteRepository.findDerivedNotesByAnalysisId(job.getAnalysisId()).stream()
```

- [ ] **Step 3: Update `AnkiNoteRestMapper`**

Replace import:

```java
import com.felixkroemer.smort.infrastructure.dynamodb.anki.DerivedNoteEntity;
```

with:

```java
import com.felixkroemer.smort.domain.anki.DerivedNote;
```

Change derived-note methods:

```java
  List<DerivedNoteResponse> toDerivedNoteResponse(List<DerivedNote> derivedNotes);

  @Mapping(source = "noteId", target = "id")
  DerivedNoteResponse toDerivedNoteResponse(DerivedNote derivedNote);
```

Keep `AnkiDeckEntity` mapping and `default Instant map(Optional<Instant> value)` unchanged.

- [ ] **Step 4: Update `AnalysisController` export accessor**

In `createDerivedNotesExport`, replace:

```java
              Stream.of(derivedNote.getBack())
```

with:

```java
              Stream.of(derivedNote.back())
```

No other controller changes needed (types inferred from service/mapper).

- [ ] **Step 5: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteService.java \
  src/main/java/com/felixkroemer/smort/domain/deck/DeckImportService.java \
  src/main/java/com/felixkroemer/smort/domain/anki/AnalysisBulkFormatService.java \
  src/main/java/com/felixkroemer/smort/application/anki/mapping/AnkiNoteRestMapper.java \
  src/main/java/com/felixkroemer/smort/application/anki/AnalysisController.java
git commit -m "refactor(anki): return domain derived notes from AnkiNoteService"
```

---

### Task 7: Migrate deck draft note and deck chat returns to domain

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/DeckService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/deck/mapping/DraftNoteRestMapper.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnalysisService.java` (package-private `getMeta`)

**Interfaces:**
- Consumes: `DraftNote`, `ChatMessage`, `DraftNoteEntityMapper`, `ChatMessageEntityMapper`.
- Produces:
  - `DeckService.getDraftNote(UUID) -> DraftNote`
  - `DeckService.chat(UUID, String) -> List<ChatMessage>`
  - `DeckService.getChat(UUID) -> List<ChatMessage>`
  - `DeckService.storeDraftNote(UUID) -> List<ChatMessage>`
  - `DeckService.getMeta(UUID)` package-private
  - `AnalysisService.getMeta(UUID)` package-private
  - `DraftNoteRestMapper.toDraftNoteResponse(DraftNote)`

- [ ] **Step 1: Update `DeckService`**

Add imports:

```java
import com.felixkroemer.smort.domain.chat.ChatMessage;
import com.felixkroemer.smort.domain.chat.mapping.ChatMessageEntityMapper;
```

Add field:

```java
  private final ChatMessageEntityMapper chatMessageEntityMapper;
```

Change `getDraftNote` and add private entity helper:

```java
  public DraftNote getDraftNote(UUID deckId) {
    return draftNoteEntityMapper.toDraftNote(getDraftNoteEntity(deckId));
  }

  private DraftNoteEntity getDraftNoteEntity(UUID deckId) {
    return draftNoteRepository
        .findDraftNote(deckId)
        .orElseThrow(() -> new NotFoundException("Could not find draft note. deckId={}", deckId));
  }
```

Change chat return types:

```java
  public List<ChatMessage> chat(UUID deckId, String message) {
    // existing body unchanged
  }

  public List<ChatMessage> getChat(UUID deckId) {
    return chatOrchestrationService.getChat(DeckKeys.deckPk(deckId), deckId);
  }
```

Change `storeDraftNote`:

```java
  public List<ChatMessage> storeDraftNote(UUID deckId) {
    getMeta(deckId);
    var draft = getDraftNoteEntity(deckId);

    var note =
        noteEntityMapper.toNoteEntity(
            deckId, UUID.randomUUID(), new NoteSchema(draft.getFront(), draft.getBack()), "default");

    var addNoteMessageEntity =
        ChatMessageEntity.toolCall(
            DeckKeys.deckPk(deckId),
            deckId,
            Optional.empty(),
            UUID.randomUUID().toString(),
            Optional.empty(),
            UUID.randomUUID().toString(),
            DeckChatToolType.ADD_NOTE.name(),
            Optional.empty(),
            true,
            Map.of("front", draft.getFront(), "back", draft.getBack()));

    var txBuilder = TransactWriteItemsEnhancedRequest.builder();
    deckRepository.saveNoteInTx(txBuilder, note);
    draftNoteRepository.deleteInTxIfPresent(txBuilder, deckId);
    chatRepository.saveInTx(txBuilder, addNoteMessageEntity);
    enhancedClient.transactWriteItems(txBuilder.build());

    return List.of(chatMessageEntityMapper.toChatMessage(addNoteMessageEntity));
  }
```

Change `getMeta` visibility to package-private:

```java
  DeckMetaEntity getMeta(UUID deckId) {
    return deckRepository
        .findDeckMetaByDeckId(deckId)
        .orElseThrow(() -> new NotFoundException("Could not find deck by id. deckId={}", deckId));
  }
```

Keep all other methods unchanged.

- [ ] **Step 2: Update `DraftNoteRestMapper`**

Replace import:

```java
import com.felixkroemer.smort.infrastructure.dynamodb.deck.DraftNoteEntity;
```

with:

```java
import com.felixkroemer.smort.domain.deck.DraftNote;
```

Change method signature:

```java
  DraftNoteResponse toDraftNoteResponse(DraftNote draftNote);
```

- [ ] **Step 3: Make `AnalysisService.getMeta` package-private**

In `AnalysisService.java`, change:

```java
  public AnalysisMetaEntity getMeta(UUID analysisId) {
```

to:

```java
  AnalysisMetaEntity getMeta(UUID analysisId) {
```

Callers (`AnalysisService`, `AnalysisImportService`) are in the same `domain.anki` package.

- [ ] **Step 4: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/deck/DeckService.java \
  src/main/java/com/felixkroemer/smort/application/deck/mapping/DraftNoteRestMapper.java \
  src/main/java/com/felixkroemer/smort/domain/anki/AnalysisService.java
git commit -m "refactor(deck): return domain draft notes and chat messages"
```

---

### Task 8: Final boundary check and cleanup

**Files:**
- Verify/modify: any application/infrastructure imports left inconsistent by Tasks 1–7.

**Interfaces:**
- Consumes: all previous tasks.
- Produces: clean application layer free of migrated entity imports.

- [ ] **Step 1: Check application layer entity imports**

Run:

```bash
grep -rn "infrastructure\.dynamodb\.\(deck\|anki\|chat\)\..*Entity" src/main/java/com/felixkroemer/smort/application || true
```

Expected remaining allowed matches only:
- `AnkiDeckEntity` in `AnkiNoteRestMapper` / `AnalysisController` (read-only Anki import types, out of scope)
- `AnkiNoteEntity`/`AnkiNoteTypeEntity` in `AnalysisController` (out of scope)

If any `NoteEntity`, `DerivedNoteEntity`, `JottingEntity`, `DraftNoteEntity`, or `ChatMessageEntity` import remains in `application/`, remove it and update the mapper/controller to the corresponding domain type.

- [ ] **Step 2: Check service public entity return types**

Run:

```bash
grep -rn "public .*\(NoteEntity\|DerivedNoteEntity\|JottingEntity\|DraftNoteEntity\|ChatMessageEntity\)" src/main/java/com/felixkroemer/smort/domain || true
```

Expected: no public service methods returning the migrated entities. `DeckService.getMeta`, `AnalysisService.getMeta`, and private helpers use package-private/private visibility.

If any are found, fix them to return the domain type or reduce visibility using the same mapping pattern as previous tasks.

- [ ] **Step 3: Review full diff and commit any fixes**

If Step 1 or Step 2 required edits, commit them:

```bash
git add -A
git commit -m "refactor(domain): finish phase 1 boundary cleanup"
```

If no edits were needed, do not create an empty commit; report the check results.

- [ ] **Step 4: Final verification note**

Compilation remains skipped per AGENTS.md. Report changed files and confirm both grep checks.
