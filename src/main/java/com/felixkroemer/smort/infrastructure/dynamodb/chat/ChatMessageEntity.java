package com.felixkroemer.smort.infrastructure.dynamodb.chat;

import com.felixkroemer.smort.domain.chat.ChatActor;
import com.felixkroemer.smort.domain.chat.ChatMessageType;
import com.felixkroemer.smort.infrastructure.dynamodb.keys.sort.ChatKeys;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbSortKey;

@DynamoDbBean
@Getter
@Setter
@NoArgsConstructor
public class ChatMessageEntity extends AbstractChatMessageEntity {

  @Getter(onMethod_ = @DynamoDbPartitionKey)
  private String pk;

  @Getter(onMethod_ = @DynamoDbSortKey)
  private String sk;

  private String entityId;

  private ChatMessageEntity(
      String pk,
      String entityId,
      ChatActor actor,
      ChatMessageType type,
      Optional<String> message,
      String responseId,
      Optional<String> previousResponseId,
      Instant createdAt,
      Optional<String> callId,
      Optional<String> toolName,
      Map<String, String> arguments) {
    super(type, actor, message, callId, toolName, arguments, responseId, previousResponseId, createdAt);
    this.entityId = entityId;
    this.pk = pk;
    this.sk = ChatKeys.chatMessageSk(entityId, createdAt, responseId, actor);
  }

  public static <T> ChatMessageEntity userText(
      String pk,
      T entityId,
      String message,
      String responseId,
      Optional<String> previousResponseId) {
    return new ChatMessageEntity(
        pk,
        String.valueOf(entityId),
        ChatActor.USER,
        ChatMessageType.TEXT,
        Optional.of(message),
        responseId,
        previousResponseId,
        Instant.now(),
        Optional.empty(),
        Optional.empty(),
        Map.of());
  }

  public static <T> ChatMessageEntity assistantText(
      String pk,
      T entityId,
      String message,
      String responseId,
      Optional<String> previousResponseId) {
    return new ChatMessageEntity(
        pk,
        String.valueOf(entityId),
        ChatActor.ASSISTANT,
        ChatMessageType.TEXT,
        Optional.of(message),
        responseId,
        previousResponseId,
        Instant.now(),
        Optional.empty(),
        Optional.empty(),
        Map.of());
  }

  public static <T> ChatMessageEntity assistantToolCall(
      String pk,
      T entityId,
      String responseId,
      Optional<String> previousResponseId,
      String callId,
      String toolName,
      Map<String, String> arguments) {
    return new ChatMessageEntity(
        pk,
        String.valueOf(entityId),
        ChatActor.ASSISTANT,
        ChatMessageType.TOOL_CALL,
        Optional.empty(),
        responseId,
        previousResponseId,
        Instant.now(),
        Optional.of(callId),
        Optional.of(toolName),
        arguments);
  }

  public static <T> ChatMessageEntity userToolCall(
      String pk,
      T entityId,
      String responseId,
      Optional<String> previousResponseId,
      String callId,
      String toolName,
      Map<String, String> arguments) {
    return new ChatMessageEntity(
        pk,
        String.valueOf(entityId),
        ChatActor.USER,
        ChatMessageType.TOOL_CALL,
        Optional.empty(),
        responseId,
        previousResponseId,
        Instant.now(),
        Optional.of(callId),
        Optional.of(toolName),
        arguments);
  }
}
