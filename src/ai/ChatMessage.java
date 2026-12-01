package ai;

import java.util.Objects;

/** A bounded, plain-text turn in a tutor conversation. */
public record ChatMessage(Role role, String text) {
    public static final int MAX_PLAYER_LENGTH = 1000;
    public static final int MAX_REPLY_LENGTH = 3200;
    public enum Role { TUTOR, PLAYER }
    public ChatMessage {
        Objects.requireNonNull(role, "Missing message role.");
        text = TutorText.required(text, "Empty chat message.").replaceAll("[\\t ]+", " ");
        text = TutorText.bounded(text, role == Role.PLAYER ? MAX_PLAYER_LENGTH : MAX_REPLY_LENGTH);
    }
}
