package ai;

import java.util.List;

/** Teaches the dictionary pairs in order when the online tutor is unavailable. */
public final class OfflineTutorChat implements TutorChat {
    @Override public String reply(TutorChatRequest request) {
        if (request.playerMessage().isEmpty()) {
            return "Hi there! It's good to see you. Live chat is unavailable right now. If you'd like to explore a word together, type \"practice words\".";
        }
        List<LessonWord> words = request.topic().words();
        String message = AiResponseParser.simplify(request.playerMessage());
        if (message.matches("(?:let s |lets |can we |i want to )?practice(?: words| vocabulary)?|teach me (?:a word|some words|words)|next word")) {
            int index = 0;
            for (ChatMessage turn : request.history()) {
                if (turn.role() != ChatMessage.Role.TUTOR) continue;
                for (int i = 0; i < words.size(); i++) {
                    if (turn.text().startsWith(cardLabel(i))) index = (i + 1) % words.size();
                }
            }
            return cardLabel(index) + translation(words.get(index));
        }
        return "Live chat is unavailable right now. Try sending a message again, or type \"practice words\" to explore saved vocabulary.";
    }

    private static String cardLabel(int index) {
        return "Saved word " + (index + 1) + ". ";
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
