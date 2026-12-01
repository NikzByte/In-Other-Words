package ai;

import java.util.Objects;

/** Uses Gemini for a short, lesson-specific tutor conversation. */
public final class GeminiTutorChat implements TutorChat {
    private final GeminiClient client;
    public GeminiTutorChat(GeminiClient client) { this.client = Objects.requireNonNull(client); }

    @Override public String reply(TutorChatRequest request) throws AiException {
        String reply = cleanTutorText(client.generate(PromptBuilder.tutorSystemInstruction(),
                PromptBuilder.tutorUserMessage(request), 900, false));
        String normalized = AiResponseParser.simplify(reply);
        boolean repeated = request.history().stream().anyMatch(message -> message.role() == ChatMessage.Role.TUTOR
                && AiResponseParser.simplify(message.text()).equals(normalized));
        if (!repeated) return reply;
        return cleanTutorText(client.generate(PromptBuilder.tutorSystemInstruction(),
                PromptBuilder.tutorUserMessage(request) + "\nAnswer the latest message afresh. Your previous draft repeated an earlier reply.",
                900, false));
    }

    static String cleanTutorText(String raw) throws AiException {
        String clean = raw == null ? "" : raw.replaceAll("[*#`]", "").replaceAll("[\\p{Cntrl}&&[^\\n]]+", " ")
                .strip().replaceFirst("(?i)^AI Tutor\\s*:\\s*", "").strip();
        if (clean.isEmpty()) throw new AiException("The tutor reply was empty.");
        return new ChatMessage(ChatMessage.Role.TUTOR, clean).text();
    }
}
