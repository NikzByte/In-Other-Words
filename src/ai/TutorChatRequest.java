package ai;

import java.util.List;
import java.util.Objects;

/** A lesson, its recent dialogue, and the new message (empty for the greeting). */
public record TutorChatRequest(LessonTopic topic, List<ChatMessage> history, String playerMessage) {
    public TutorChatRequest {
        Objects.requireNonNull(topic, "Missing lesson.");
        history = List.copyOf(history.subList(Math.max(0, history.size() - 10), history.size()));
        playerMessage = TutorText.playerInput(playerMessage);
    }
}
