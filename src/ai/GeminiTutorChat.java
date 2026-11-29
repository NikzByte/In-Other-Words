package ai;

import java.util.Objects;

/** Uses Gemini for a short, lesson-specific tutor conversation. */
public final class GeminiTutorChat implements TutorChat {
    private final GeminiClient client;
    public GeminiTutorChat(GeminiClient client) { this.client = Objects.requireNonNull(client); }

    @Override public String reply(TutorChatRequest request) throws AiException {
        return cleanTutorText(client.generate(PromptBuilder.tutorSystemInstruction(),
                PromptBuilder.tutorUserMessage(request), 220, false));
    }

    static String cleanTutorText(String raw) throws AiException {
        String clean = raw == null ? "" : raw.replaceAll("[*#`]", "").replaceAll("[\\p{Cntrl}\\s]+", " ")
                .strip().replaceFirst("(?i)^AI Tutor\\s*:\\s*", "").strip();
        if (clean.isEmpty()) throw new AiException("The tutor reply was empty.");
        return new ChatMessage(ChatMessage.Role.TUTOR, clean).text();
    }
}
