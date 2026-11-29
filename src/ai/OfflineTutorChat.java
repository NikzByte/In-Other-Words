package ai;

import java.util.List;

/** Teaches the dictionary pairs in order when the online tutor is unavailable. */
public final class OfflineTutorChat implements TutorChat {
    @Override public String reply(TutorChatRequest request) {
        List<LessonWord> words = request.topic().words();
        if (request.playerMessage().isEmpty()) {
            return "Hi! Let's practice " + words.size() + " words from “" + request.topic().title()
                    + "”. " + card(words, 0);
        }
        long earlierReplies = request.history().stream().filter(m -> m.role() == ChatMessage.Role.PLAYER).count();
        int index = (int) Math.min(earlierReplies, words.size() - 1);
        LessonWord word = words.get(index);
        String attempt = " " + AiResponseParser.simplify(request.playerMessage()) + " ";
        LessonWord used = word.quizPairs().stream()
                .filter(w -> attempt.contains(" " + AiResponseParser.simplify(w.text()) + " ")).findFirst().orElse(null);
        String response = used != null ? "Nice, you used “" + used.text() + "”!"
                : "Good try! " + translation(word);
        return response + (index + 1 < words.size() ? " " + card(words, index + 1)
                : " That's every word in this lesson. Click “I'm ready for the quiz” when you're ready.");
    }

    private static String card(List<LessonWord> words, int index) {
        return "Word " + (index + 1) + " of " + words.size() + ": " + translation(words.get(index))
                + " Try using it in a sentence!";
    }

    private static String translation(LessonWord word) {
        List<LessonWord> pairs = word.quizPairs();
        if (pairs.isEmpty()) return word.explanation();
        String explanation = pairs.get(0).explanation();
        if (pairs.size() == 1) return explanation;
        return pairs.stream().map(w -> "“" + w.text() + "” means “" + w.meaning() + "”")
                .collect(java.util.stream.Collectors.joining(". ", "In " + word.dialect() + ": ", "."));
    }
}
