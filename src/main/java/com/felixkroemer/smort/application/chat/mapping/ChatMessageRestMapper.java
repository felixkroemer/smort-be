package com.felixkroemer.smort.application.chat.mapping;

import com.felixkroemer.smort.application.chat.dto.ChatMessageResponse;
import com.felixkroemer.smort.domain.chat.ChatMessage;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ChatMessageRestMapper {

  List<ChatMessageResponse> toChatMessageResponse(List<ChatMessage> chatMessages);

  ChatMessageResponse toChatMessageResponse(ChatMessage chatMessage);
}
