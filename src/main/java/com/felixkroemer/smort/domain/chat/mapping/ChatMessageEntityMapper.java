package com.felixkroemer.smort.domain.chat.mapping;

import com.felixkroemer.smort.domain.chat.ChatMessage;
import com.felixkroemer.smort.infrastructure.dynamodb.chat.ChatMessageEntity;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ChatMessageEntityMapper {

  ChatMessage toChatMessage(ChatMessageEntity entity);
}
