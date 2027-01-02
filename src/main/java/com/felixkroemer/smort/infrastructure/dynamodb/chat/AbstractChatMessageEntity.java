package com.felixkroemer.smort.infrastructure.dynamodb.chat;

import com.felixkroemer.smort.domain.chat.ChatActor;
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

  private ChatMessageType type;

  private ChatActor actor;

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> message;

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> callId;

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> toolName;

  private Map<String, String> arguments = Map.of();

  private String responseId;

  @Getter(onMethod_ = @DynamoDbConvertedBy(OptionalStringConverter.class))
  private Optional<String> previousResponseId;

  private Instant createdAt;
}
