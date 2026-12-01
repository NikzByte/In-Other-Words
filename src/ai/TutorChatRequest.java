package ai;

import java.util.List;
import java.util.Objects;

/** A lesson, its recent dialogue, and the new message (empty for the greeting). */
public record TutorChatRequest(LessonTopic topic, List<ChatMessage> history, String playerMessage) {
    public TutorChatRequest {
        Objects.requireNonNull(topic, "Missing lesson.");
        // Keep the model context bounded across long conversations.
        history = List.copyOf(history.subList(Math.max(0, history.size() - 17), history.size()));
        playerMessage = TutorText.bounded(playerMessage == null ? "" : playerMessage.strip(), ChatMessage.MAX_PLAYER_LENGTH);
    }
}
