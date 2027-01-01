package com.felixkroemer.smort.infrastructure.dynamodb.chat;

import com.felixkroemer.smort.domain.chat.ChatMessageType;
import com.felixkroemer.smort.infrastructure.dynamodb.OptionalStringConverter;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbConvertedBy;

@DynamoDbBean
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public abstract class AbstractChatMessageEntity {

  private ChatMessageType type; // "TEXT" or "TOOL_CALL"

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> response; // only populated for TEXT

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> message; // only populated for TEXT

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> callId; // only populated for TOOL_CALL

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> toolName; // only populated for TOOL_CALL

  private Map<String, String> arguments = Map.of(); // only populated for TOOL_CALL

  private boolean userInitiated; // only relevant for TOOL_CALL

  private String responseId;

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> previousResponseId;

  private Instant createdAt;
}
