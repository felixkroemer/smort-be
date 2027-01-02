package com.felixkroemer.smort.domain.deck;

import com.felixkroemer.smort.common.exception.NotFoundException;
import com.felixkroemer.smort.domain.chat.ChatMessage;
import com.felixkroemer.smort.domain.chat.ChatResponse;
import com.felixkroemer.smort.domain.chat.DeckChatContext;
import com.felixkroemer.smort.domain.chat.DraftNoteToolChatResponse;
import com.felixkroemer.smort.domain.chat.ToolCallHandler;
import com.felixkroemer.smort.domain.chat.llm.DeckChatToolType;
import com.felixkroemer.smort.domain.chat.mapping.ChatMessageEntityMapper;
import com.felixkroemer.smort.domain.chat.orchestration.ChatOrchestrationService;
import com.felixkroemer.smort.domain.common.NoteSchema;
import com.felixkroemer.smort.domain.deck.mapping.DraftNoteEntityMapper;
import com.felixkroemer.smort.domain.deck.mapping.NoteEntityMapper;
import com.felixkroemer.smort.domain.user.FormattingSettingsResolver;
import com.felixkroemer.smort.domain.user.UserService;
import com.felixkroemer.smort.infrastructure.dynamodb.chat.ChatMessageEntity;
import com.felixkroemer.smort.infrastructure.dynamodb.chat.ChatRepository;
import com.felixkroemer.smort.infrastructure.dynamodb.deck.DeckMetaEntity;
import com.felixkroemer.smort.infrastructure.dynamodb.deck.DeckRepository;
import com.felixkroemer.smort.infrastructure.dynamodb.deck.DraftNoteEntity;
import com.felixkroemer.smort.infrastructure.dynamodb.deck.DraftNoteRepository;
import com.felixkroemer.smort.infrastructure.dynamodb.keys.partition.DeckKeys;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.model.TransactWriteItemsEnhancedRequest;

@Service
@RequiredArgsConstructor
public class DeckService {

  private final DeckRepository deckRepository;
  private final ChatRepository chatRepository;
  private final DraftNoteRepository draftNoteRepository;
  private final DraftNoteEntityMapper draftNoteEntityMapper;
  private final ChatMessageEntityMapper chatMessageEntityMapper;
  private final DynamoDbEnhancedClient enhancedClient;
  private final ChatOrchestrationService chatOrchestrationService;
  private final UserService userService;
  private final FormattingSettingsResolver formattingSettingsResolver;
  private final NoteEntityMapper noteEntityMapper;

  public DeckMetaEntity getDeck(UUID deckId) {
    return getMeta(deckId);
  }

  public List<DeckMetaEntity> getDecks() {
    return deckRepository.findDeckMetasByUserId(userService.getUser().id());
  }

  public DeckSettings getDeckSettings(UUID deckId) {
    return getMeta(deckId).getDeckSettings();
  }

  public DeckSettings updateDeckSettings(
      UUID deckId,
      Optional<String> formattingMode,
      Optional<UUID> templateId,
      Optional<String> formatInstructions) {
    var deckMeta = getMeta(deckId);
    formattingMode.ifPresent(deckMeta.getDeckSettings()::setFormattingMode);
    templateId.ifPresent(deckMeta.getDeckSettings()::setTemplateId);
    formatInstructions.ifPresent(deckMeta.getDeckSettings()::setFormatInstructions);
    deckRepository.saveDeckMeta(deckMeta);
    return deckMeta.getDeckSettings();
  }

  public void deleteDeck(UUID deckId) {
    getMeta(deckId);
    deckRepository.deleteDeckMetaAndKeysByDeckId(deckId);
    chatRepository.deleteAll(DeckKeys.deckPk(deckId));
  }

  public void clearNotes(UUID deckId) {
    deckRepository.deleteNotesByDeckId(deckId);
  }

  public void deleteNotes(UUID deckId, List<UUID> noteIds) {
    deckRepository.deleteNotes(deckId, noteIds);
  }

  public void moveNotes(UUID deckId, UUID targetDeckId, List<UUID> noteIds) {
    getMeta(deckId);
    getMeta(targetDeckId);

    var notes = deckRepository.findNotesByDeckIdAndNoteIds(deckId, noteIds);

    var txBuilder = TransactWriteItemsEnhancedRequest.builder();
    for (var note : notes) {
      deckRepository.deleteNoteInTx(txBuilder, deckId, note.getEntityId());
      note.setPk(DeckKeys.deckPk(targetDeckId));
      deckRepository.saveNoteInTx(txBuilder, note);
    }
    enhancedClient.transactWriteItems(txBuilder.build());
  }

  public List<ChatMessage> chat(UUID deckId, String message) {
    var deckMeta = getMeta(deckId);
    var notes = deckRepository.findNotesByDeckId(deckId);
    var draft = draftNoteRepository.findDraftNote(deckId).map(draftNoteEntityMapper::toDraftNote);
    var formatInstructions = formattingSettingsResolver.resolve(deckMeta.getDeckSettings());
    var ctx =
        new DeckChatContext(
            deckId,
            deckMeta.getName(),
            notes.stream()
                .map(n -> "Front: %s\nBack: %s".formatted(n.getFront(), n.getBack()))
                .toList(),
            draft);

    Map<Class<? extends ChatResponse>, ToolCallHandler> toolHandlers =
        Map.of(
            DraftNoteToolChatResponse.class,
            (tx, toolCall) -> {
              var m = (DraftNoteToolChatResponse) toolCall;
              draftNoteRepository.saveInTx(tx, new DraftNoteEntity(deckId, m.front(), m.back()));
            });

    return chatOrchestrationService.deckChat(
        DeckKeys.deckPk(deckId), ctx, message, formatInstructions, toolHandlers);
  }

  public List<ChatMessage> getChat(UUID deckId) {
    return chatOrchestrationService.getChat(DeckKeys.deckPk(deckId), deckId);
  }

  public void clearChat(UUID deckId) {
    chatRepository.deleteChat(DeckKeys.deckPk(deckId), deckId);
  }

  public DraftNote getDraftNote(UUID deckId) {
    return draftNoteEntityMapper.toDraftNote(getDraftNoteEntity(deckId));
  }

  private DraftNoteEntity getDraftNoteEntity(UUID deckId) {
    return draftNoteRepository
        .findDraftNote(deckId)
        .orElseThrow(() -> new NotFoundException("Could not find draft note. deckId={}", deckId));
  }

  public void clearDraftNote(UUID deckId) {
    draftNoteRepository.delete(deckId);
  }

  public List<ChatMessage> storeDraftNote(UUID deckId) {
    getMeta(deckId);
    var draft = getDraftNoteEntity(deckId);

    var note =
        noteEntityMapper.toNoteEntity(
            deckId, UUID.randomUUID(), new NoteSchema(draft.getFront(), draft.getBack()), "default");

    var addNoteMessageEntity =
        ChatMessageEntity.userToolCall(
            DeckKeys.deckPk(deckId),
            deckId,
            UUID.randomUUID().toString(),
            Optional.empty(),
            UUID.randomUUID().toString(),
            DeckChatToolType.ADD_NOTE.name(),
            Map.of("front", draft.getFront(), "back", draft.getBack()));

    var txBuilder = TransactWriteItemsEnhancedRequest.builder();
    deckRepository.saveNoteInTx(txBuilder, note);
    draftNoteRepository.deleteInTxIfPresent(txBuilder, deckId);
    chatRepository.saveInTx(txBuilder, addNoteMessageEntity);
    enhancedClient.transactWriteItems(txBuilder.build());

    return List.of(chatMessageEntityMapper.toChatMessage(addNoteMessageEntity));
  }

  DeckMetaEntity getMeta(UUID deckId) {
    return deckRepository
        .findDeckMetaByDeckId(deckId)
        .orElseThrow(() -> new NotFoundException("Could not find deck by id. deckId={}", deckId));
  }
}
