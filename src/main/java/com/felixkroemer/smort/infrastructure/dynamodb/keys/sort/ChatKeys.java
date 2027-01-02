package com.felixkroemer.smort.infrastructure.dynamodb.keys.sort;

import com.felixkroemer.smort.domain.chat.ChatActor;
import java.time.Instant;

public final class ChatKeys {

  public static String chatMessageSk(
      String entityId, Instant createdAt, String responseId, ChatActor actor) {
    return "CHAT#" + (actor == ChatActor.USER ? "U#" : "C#") + entityId + "#" + createdAt + "#" + responseId;
  }

  public static <T> String llmChatMessagesPrefix(T entityId) {
    return "CHAT#C#" + entityId + "#";
  }

  public static <T> String userChatMessagesPrefix(T entityId) {
    return "CHAT#U#" + entityId + "#";
  }
}
