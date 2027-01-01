# Phase 2 Anki Import Entity Boundaries Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove the remaining infrastructure types from controller/application-facing service signatures and mappers by introducing domain models for read-only Anki import types and moving `BulkFormatStatus` to domain, while leaving internal entity access inside services/repositories.

**Architecture:** Services keep loading and mutating infrastructure entities internally through repositories. Public service methods that controllers or other domain services consume return domain objects mapped through MapStruct entity→domain mappers. Application REST mappers map domain objects to DTOs. `DeckKeys`/`AnalysisKeys` are hidden behind service methods so controllers do not import infrastructure key builders.

**Tech Stack:** Java 25, Spring Boot 4, Lombok, MapStruct 1.6.3, AWS SDK DynamoDB enhanced client, JPA/SQLite.

## Global Constraints

- Follow existing mapper convention: `@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)` in `domain/<area>/mapping/`.
- Do not add tests unless explicitly requested (per AGENTS.md).
- Do NOT run or debug compilation/tests (`./mvnw compile`, `./mvnw test`, etc.); human verifies compilation later (per AGENTS.md).
- Do not change REST endpoint paths, request/response field names, or JSON wire shape.
- Never commit `.idea/`.
- Commit each task separately on `feat/no-entity-leaks` in the worktree `.worktrees/feat-no-entity-leaks`.
- `AnkiDeck` domain model is minimal `(Long id, String name)`; do NOT add an `AnkiCard` domain model.
- Card count (`deck.getCards().size()`) remains internal to `AnalysisImportService`.

---

### Task 1: Move `BulkFormatStatus` to `domain.common`

**Files:**
- Create: `src/main/java/com/felixkroemer/smort/domain/common/BulkFormatStatus.java`
- Delete: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/BulkFormatStatus.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/common/BulkFormat.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/common/BulkFormatEngine.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnalysisBulkFormatService.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/DeckBulkFormatService.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/DeckImportService.java`
- Modify: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/BulkFormatEntity.java`
- Modify: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/BulkFormatRepository.java`
- Modify: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/anki/AnalysisBulkFormatEntity.java`
- Modify: `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/deck/DeckBulkFormatEntity.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/anki/mapping/BulkFormatRestMapper.java`

**Interfaces:**
- Produces: `com.felixkroemer.smort.domain.common.BulkFormatStatus` with the same constants (`PENDING`, `IN_PROGRESS`, `WAITING_RETRY`, `COMPLETED`, `FAILED`, `CANCELLED`).
- Behavior: enum names and DynamoDB serialized values are unchanged.

- [ ] **Step 1: Create the domain enum**

`src/main/java/com/felixkroemer/smort/domain/common/BulkFormatStatus.java`:

```java
package com.felixkroemer.smort.domain.common;

public enum BulkFormatStatus {
  PENDING,
  IN_PROGRESS,
  WAITING_RETRY,
  COMPLETED,
  FAILED,
  CANCELLED
}
```

- [ ] **Step 2: Delete the infrastructure enum**

Delete `src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/BulkFormatStatus.java`.

- [ ] **Step 3: Update imports**

Remove the infrastructure import where the file is now in the same package (`domain.common` or `infrastructure.dynamodb`), and replace it with the domain import where needed:

- `domain/common/BulkFormat.java`: remove `import com.felixkroemer.smort.infrastructure.dynamodb.BulkFormatStatus;` (now same package).
- `domain/common/BulkFormatEngine.java`: remove `import com.felixkroemer.smort.infrastructure.dynamodb.BulkFormatStatus;` (now same package).
- `domain/anki/AnalysisBulkFormatService.java`: replace the infra import with `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`.
- `domain/deck/DeckBulkFormatService.java`: replace the infra import with `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`.
- `domain/deck/DeckImportService.java`: replace the infra import with `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`.
- `infrastructure/dynamodb/BulkFormatEntity.java`: remove the old same-package import (none existed); add `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`.
- `infrastructure/dynamodb/BulkFormatRepository.java`: add `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`.
- `infrastructure/dynamodb/anki/AnalysisBulkFormatEntity.java`: replace the infra import with `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`.
- `infrastructure/dynamodb/deck/DeckBulkFormatEntity.java`: replace the infra import with `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`.
- `application/anki/mapping/BulkFormatRestMapper.java`: replace the infra import with `import com.felixkroemer.smort.domain.common.BulkFormatStatus;`. Keep the `default String map(BulkFormatStatus status)` method.

- [ ] **Step 4: Review and commit**

Inspect the diff. Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/common/BulkFormatStatus.java \
  src/main/java/com/felixkroemer/smort/domain/common/BulkFormat.java \
  src/main/java/com/felixkroemer/smort/domain/common/BulkFormatEngine.java \
  src/main/java/com/felixkroemer/smort/domain/anki/AnalysisBulkFormatService.java \
  src/main/java/com/felixkroemer/smort/domain/deck/DeckBulkFormatService.java \
  src/main/java/com/felixkroemer/smort/domain/deck/DeckImportService.java \
  src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/BulkFormatEntity.java \
  src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/BulkFormatRepository.java \
  src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/anki/AnalysisBulkFormatEntity.java \
  src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/deck/DeckBulkFormatEntity.java \
  src/main/java/com/felixkroemer/smort/application/anki/mapping/BulkFormatRestMapper.java
git rm src/main/java/com/felixkroemer/smort/infrastructure/dynamodb/BulkFormatStatus.java
git commit -m "refactor(domain): move BulkFormatStatus to domain.common"
```

---

### Task 2: Add Anki import domain models and mappers

**Files:**
- Create: `src/main/java/com/felixkroemer/smort/domain/anki/AnkiDeck.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteType.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/anki/mapping/AnkiDeckEntityMapper.java`
- Create: `src/main/java/com/felixkroemer/smort/domain/anki/mapping/AnkiNoteTypeEntityMapper.java`

**Interfaces:**
- Produces:
  - `record AnkiDeck(Long id, String name)`
  - `record AnkiNoteType(Long id, String name, List<String> fields)`
  - `AnkiDeckEntityMapper.toAnkiDeck(AnkiDeckEntity) -> AnkiDeck`
  - `AnkiDeckEntityMapper.toAnkiDecks(List<AnkiDeckEntity>) -> List<AnkiDeck>`
  - `AnkiNoteTypeEntityMapper.toAnkiNoteType(AnkiNoteTypeEntity) -> AnkiNoteType`

- [ ] **Step 1: Create `AnkiDeck.java`**

```java
package com.felixkroemer.smort.domain.anki;

public record AnkiDeck(Long id, String name) {}
```

- [ ] **Step 2: Create `AnkiNoteType.java`**

```java
package com.felixkroemer.smort.domain.anki;

import java.util.List;

public record AnkiNoteType(Long id, String name, List<String> fields) {}
```

- [ ] **Step 3: Create `AnkiDeckEntityMapper.java`**

`src/main/java/com/felixkroemer/smort/domain/anki/mapping/AnkiDeckEntityMapper.java`:

```java
package com.felixkroemer.smort.domain.anki.mapping;

import com.felixkroemer.smort.domain.anki.AnkiDeck;
import com.felixkroemer.smort.infrastructure.sqlite.anki.AnkiDeckEntity;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AnkiDeckEntityMapper {

  AnkiDeck toAnkiDeck(AnkiDeckEntity entity);

  List<AnkiDeck> toAnkiDecks(List<AnkiDeckEntity> entities);
}
```

`AnkiDeckEntity.cards` has no target property, which is allowed; only unmapped target properties are errors.

- [ ] **Step 4: Create `AnkiNoteTypeEntityMapper.java`**

`src/main/java/com/felixkroemer/smort/domain/anki/mapping/AnkiNoteTypeEntityMapper.java`:

```java
package com.felixkroemer.smort.domain.anki.mapping;

import com.felixkroemer.smort.domain.anki.AnkiNoteType;
import com.felixkroemer.smort.infrastructure.sqlite.anki.AnkiNoteTypeEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AnkiNoteTypeEntityMapper {

  AnkiNoteType toAnkiNoteType(AnkiNoteTypeEntity entity);
}
```

- [ ] **Step 5: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/anki/AnkiDeck.java \
  src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteType.java \
  src/main/java/com/felixkroemer/smort/domain/anki/mapping/AnkiDeckEntityMapper.java \
  src/main/java/com/felixkroemer/smort/domain/anki/mapping/AnkiNoteTypeEntityMapper.java
git commit -m "feat(domain): add Anki deck and note type domain models and mappers"
```

---

### Task 3: Migrate deck listing to domain

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnalysisImportService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/anki/mapping/AnkiNoteRestMapper.java`

**Interfaces:**
- Consumes: `AnkiDeck`, `AnkiDeckEntityMapper`.
- Produces:
  - `AnalysisImportService.getDecks(UUID analysisId) -> List<AnkiDeck>`
  - `AnkiNoteRestMapper.toAnkiDeckResponse(List<AnkiDeck>)` and `toAnkiDeckResponse(AnkiDeck)`

- [ ] **Step 1: Update `AnalysisImportService`**

Add imports:

```java
import com.felixkroemer.smort.domain.anki.mapping.AnkiDeckEntityMapper;
```

Add field:

```java
  private final AnkiDeckEntityMapper ankiDeckEntityMapper;
```

Change `getDecks`:

```java
  public List<AnkiDeck> getDecks(UUID analysisId) {
    return ankiDeckEntityMapper.toAnkiDecks(ankiNoteRepository.findDecksByAnalysisId(analysisId));
  }
```

Change `setDeck` to use a private entity helper (note count stays internal), and add the helper:

```java
  public void setDeck(UUID analysisId, Long deckId) {
    var analysis = analysisService.getMeta(analysisId);

    if (analysis.getStatus() != AnalysisStatus.DB_UPLOADED) {
      throw new SmortException(
          "Analysis is not in DB_UPLOADED state. id={}, status={}",
          analysisId,
          analysis.getStatus());
    }

    var deck = getDeckEntity(analysisId, deckId);

    analysis.setStatus(AnalysisStatus.DECK_SELECTED);
    analysis.setDeckId(deckId);
    analysis.setDeckName(deck.getName());
    analysis.setNoteCount(deck.getCards().size());
    analysisMetaRepository.save(analysis);
  }

  private AnkiDeckEntity getDeckEntity(UUID analysisId, Long deckId) {
    return ankiNoteRepository.findDecksByAnalysisId(analysisId).stream()
        .filter(d -> d.getId().equals(deckId))
        .findAny()
        .orElseThrow(
            () -> new NotFoundException("Deck not found. id={}, deckId={}", analysisId, deckId));
  }
```

Keep the `AnkiDeckEntity` import for the private helper. Add `import com.felixkroemer.smort.domain.anki.AnkiDeck;` or rely on same-package (it is in `domain.anki`, so no import needed for `AnkiDeck`).

- [ ] **Step 2: Update `AnkiNoteRestMapper`**

Replace:

```java
import com.felixkroemer.smort.infrastructure.sqlite.anki.AnkiDeckEntity;
```

with:

```java
import com.felixkroemer.smort.domain.anki.AnkiDeck;
```

Change deck methods:

```java
  List<AnkiDeckResponse> toAnkiDeckResponse(List<AnkiDeck> decks);

  AnkiDeckResponse toAnkiDeckResponse(AnkiDeck deck);
```

Keep all other methods and the `Optional<Instant>` converter unchanged.

- [ ] **Step 3: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/anki/AnalysisImportService.java \
  src/main/java/com/felixkroemer/smort/application/anki/mapping/AnkiNoteRestMapper.java
git commit -m "refactor(anki): return domain decks from AnalysisImportService"
```

---

### Task 4: Migrate note types and Anki note content boundary to domain

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteTypeService.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteService.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/DeckImportService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/anki/AnalysisController.java`

**Interfaces:**
- Consumes: `AnkiNoteType`, `AnkiNoteTypeEntityMapper`.
- Produces:
  - `AnkiNoteTypeService.getNoteTypesByAnalysisId(UUID) -> Map<Long, AnkiNoteType>`
  - `AnkiNoteTypeService.getNoteTypes(UUID) -> List<AnkiNoteType>`
  - `AnkiNoteTypeService.getContent(UUID analysisId, Long noteTypeId, List<String> flds) -> Map<String, String>`
  - `DeckImportService.toNoteEntity` uses `Map<Long, AnkiNoteType>` (private)

- [ ] **Step 1: Update `AnkiNoteTypeService`**

Add imports:

```java
import com.felixkroemer.smort.domain.anki.mapping.AnkiNoteTypeEntityMapper;
```

Add field and change the cache type:

```java
  private final AnkiNoteTypeEntityMapper ankiNoteTypeEntityMapper;
  private final Cache<UUID, Map<Long, AnkiNoteType>> noteTypeCache =
      Caffeine.newBuilder().build();
```

Keep the `AnkiNoteEntity` and `AnkiNoteTypeEntity` imports because they are used internally.

Change methods:

```java
  public Map<Long, AnkiNoteType> getNoteTypesByAnalysisId(UUID analysisId) {
    return noteTypeCache.get(
        analysisId,
        id ->
            ankiNoteRepository.findNoteTypesByAnalysisId(id).stream()
                .collect(
                    Collectors.toMap(
                        AnkiNoteTypeEntity::getId, ankiNoteTypeEntityMapper::toAnkiNoteType)));
  }

  public List<AnkiNoteType> getNoteTypes(UUID analysisId) {
    var analysis = analysisService.getAnalysis(analysisId);
    var notes = ankiNoteRepository.findNotesByAnalysisIdAndDeckId(analysisId, analysis.getDeckId());
    var deckNoteTypeIds =
        notes.stream().map(AnkiNoteEntity::getNoteTypeId).collect(Collectors.toSet());
    var allNoteTypes = ankiNoteRepository.findNoteTypesByAnalysisId(analysisId);
    return allNoteTypes.stream()
        .filter(noteType -> deckNoteTypeIds.contains(noteType.getId()))
        .map(ankiNoteTypeEntityMapper::toAnkiNoteType)
        .toList();
  }

  public Map<String, String> getContent(UUID analysisId, Long noteTypeId, List<String> flds) {
    var noteType = getNoteTypesByAnalysisId(analysisId).get(noteTypeId);
    var noteTypeFieldNames = noteType.fields();
    return IntStream.range(0, noteTypeFieldNames.size())
        .boxed()
        .collect(Collectors.toMap(noteTypeFieldNames::get, flds::get));
  }
```

`AnkiNoteType` is in the same package so no import is needed.

- [ ] **Step 2: Update `AnkiNoteService` callers**

In `getNote`, replace:

```java
        noteTypeService.getContent(analysisId, note),
```

with:

```java
        noteTypeService.getContent(analysisId, note.getNoteTypeId(), note.getFlds()),
```

In `getNotes`, replace:

```java
                    noteTypeService.getContent(analysisId, n),
```

with:

```java
                    noteTypeService.getContent(analysisId, n.getNoteTypeId(), n.getFlds()),
```

- [ ] **Step 3: Update `DeckImportService`**

Replace:

```java
import com.felixkroemer.smort.infrastructure.sqlite.anki.AnkiNoteTypeEntity;
```

with:

```java
import com.felixkroemer.smort.domain.anki.AnkiNoteType;
```

Change `toNoteEntity` signature to:

```java
  private NoteEntity toNoteEntity(
      UUID deckId,
      AnkiNote ankiNote,
      Map<Long, AnkiNoteType> noteTypes,
      Map<String, NoteTypeTemplate> templates) {
```

Replace both `noteType.getName()` calls with `noteType.name()`:

```java
    var noteType = noteTypes.get(ankiNote.getNoteTypeId());
    var template = templates.get(noteType.name());
    if (template == null) {
      throw new SmortException(
          "No template provided for note type. noteType={}", noteType.name());
    }
```

- [ ] **Step 4: Update `AnalysisController.getNoteTypes`**

Replace:

```java
import com.felixkroemer.smort.infrastructure.sqlite.anki.AnkiNoteTypeEntity;
```

with:

```java
import com.felixkroemer.smort.domain.anki.AnkiNoteType;
```

Change the method:

```java
  @GetMapping("/{analysisId}/noteTypes")
  public Map<String, List<String>> getNoteTypes(@PathVariable("analysisId") UUID analysisId) {
    var noteTypes = ankiNoteTypeService.getNoteTypes(analysisId);
    return noteTypes.stream()
        .collect(Collectors.toMap(AnkiNoteType::name, AnkiNoteType::fields));
  }
```

- [ ] **Step 5: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteTypeService.java \
  src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteService.java \
  src/main/java/com/felixkroemer/smort/domain/deck/DeckImportService.java \
  src/main/java/com/felixkroemer/smort/application/anki/AnalysisController.java
git commit -m "refactor(anki): return domain note types and remove entity from content signature"
```

---

### Task 5: Remove key-builder leaks from controllers

**Files:**
- Modify: `src/main/java/com/felixkroemer/smort/domain/deck/NoteService.java`
- Modify: `src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteService.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/deck/DeckController.java`
- Modify: `src/main/java/com/felixkroemer/smort/application/anki/AnalysisController.java`

**Interfaces:**
- Produces:
  - `NoteService.getChat(UUID deckId, UUID noteId) -> List<ChatMessage>`
  - `AnkiNoteService.getChat(UUID analysisId, Long noteId) -> List<ChatMessage>`

- [ ] **Step 1: Add `getChat` to `NoteService`**

Add inside `NoteService` (it already imports `ChatMessage`, `List`, `DeckKeys`, and `chatOrchestrationService`):

```java
  public List<ChatMessage> getChat(UUID deckId, UUID noteId) {
    return chatOrchestrationService.getChat(DeckKeys.deckPk(deckId), noteId);
  }
```

- [ ] **Step 2: Add `getChat` to `AnkiNoteService`**

Add inside `AnkiNoteService` (it already imports `ChatMessage`, `List`, `AnalysisKeys`, and `chatOrchestrationService`):

```java
  public List<ChatMessage> getChat(UUID analysisId, Long noteId) {
    return chatOrchestrationService.getChat(AnalysisKeys.analysisPk(analysisId), noteId);
  }
```

- [ ] **Step 3: Update `DeckController`**

Remove:

```java
import com.felixkroemer.smort.domain.chat.orchestration.ChatOrchestrationService;
import com.felixkroemer.smort.infrastructure.dynamodb.keys.partition.DeckKeys;
```

Remove the field:

```java
  private final ChatOrchestrationService chatOrchestrationService;
```

Change `getChat`:

```java
  @GetMapping("/{deckId}/notes/{noteId}/chat")
  public List<ChatMessageResponse> getChat(
      @PathVariable("deckId") UUID deckId, @PathVariable("noteId") UUID noteId) {
    var chatMessageResponses = noteService.getChat(deckId, noteId);
    return chatMessageRestMapper.toChatMessageResponse(chatMessageResponses);
  }
```

- [ ] **Step 4: Update `AnalysisController`**

Remove:

```java
import com.felixkroemer.smort.domain.chat.orchestration.ChatOrchestrationService;
import com.felixkroemer.smort.infrastructure.dynamodb.keys.partition.AnalysisKeys;
```

Remove the field:

```java
  private final ChatOrchestrationService chatOrchestrationService;
```

Change `getChat`:

```java
  @GetMapping("/{analysisId}/notes/{noteId}/chat")
  public List<ChatMessageResponse> getChat(
      @PathVariable("analysisId") UUID analysisId, @PathVariable("noteId") Long noteId) {
    var chatMessageResponses = ankiNoteService.getChat(analysisId, noteId);
    return chatMessageRestMapper.toChatMessageResponse(chatMessageResponses);
  }
```

- [ ] **Step 5: Review and commit**

Compilation skipped per AGENTS.md.

```bash
git add src/main/java/com/felixkroemer/smort/domain/deck/NoteService.java \
  src/main/java/com/felixkroemer/smort/domain/anki/AnkiNoteService.java \
  src/main/java/com/felixkroemer/smort/application/deck/DeckController.java \
  src/main/java/com/felixkroemer/smort/application/anki/AnalysisController.java
git commit -m "refactor(application): hide key builders behind service methods"
```

---

### Task 6: Final boundary check

**Files:**
- Verify/modify: any leftover infrastructure imports in `application/`.

**Interfaces:**
- Consumes: all previous tasks.
- Produces: application layer free of infrastructure imports.

- [ ] **Step 1: Check application layer for infrastructure imports**

Run:

```bash
grep -rn "import com.felixkroemer.smort.infrastructure" src/main/java/com/felixkroemer/smort/application || true
```

Expected: no output.

- [ ] **Step 2: Check for leaked Anki entities in public service signatures**

Run:

```bash
grep -rn "public .*\(AnkiDeckEntity\|AnkiNoteTypeEntity\|AnkiNoteEntity\)" src/main/java/com/felixkroemer/smort/domain || true
```

Expected: no output.

- [ ] **Step 3: Commit any fixes**

If Step 1 or Step 2 required edits, commit them:

```bash
git add -A
git commit -m "refactor(domain): finish phase 2 boundary cleanup"
```

If no edits were needed, do not create an empty commit; report the check results.

- [ ] **Step 4: Final verification note**

Compilation and tests remain skipped per AGENTS.md. Report changed files and confirm both checks.
