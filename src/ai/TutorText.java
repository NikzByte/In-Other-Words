package ai;

import java.util.List;

/** Shared input validation for text sent to the tutor or displayed in a lesson. */
final class TutorText {
    private TutorText() {}

    static String required(String text, String message) {
        if (text == null || text.isBlank()) throw new IllegalArgumentException(message);
        return text.strip();
    }

    static List<String> answers(List<String> answers) {
        if (answers == null || answers.isEmpty()) {
            throw new IllegalArgumentException("At least one accepted answer is required.");
        }
        return answers.stream().map(s -> required(s, "Accepted answers must not be null or blank.")).toList();
    }

    static String playerInput(String text) {
        String clean = text == null ? "" : text.strip();
        return bounded(clean, AnswerCheckRequest.MAX_REPLY_LENGTH);
    }

    static String bounded(String clean, int end) {
        if (clean.length() <= end) return clean;
        if (Character.isHighSurrogate(clean.charAt(end - 1))) end--;
        return clean.substring(0, end);
    }

    static String language(String language) {
        return language == null || language.isBlank() ? "the regional language" : language.strip();
    }
}
