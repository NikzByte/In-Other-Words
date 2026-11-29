package ai;

import java.util.Objects;

/** A bounded, plain-text turn in a tutor conversation. */
public record ChatMessage(Role role, String text) {
    public enum Role { TUTOR, PLAYER }
    public ChatMessage {
        Objects.requireNonNull(role, "Missing message role.");
        text = TutorText.required(text, "Empty chat message.").replaceAll("\\s+", " ");
        if (role == Role.PLAYER) text = TutorText.playerInput(text);
        if (text.length() > 400) {
            int cut = text.lastIndexOf(' ', 399);
            if (cut < 1) cut = Character.isHighSurrogate(text.charAt(398)) ? 398 : 399;
            text = text.substring(0, cut) + "…";
        }
    }
}
