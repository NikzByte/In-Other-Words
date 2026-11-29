package ai;

import java.util.List;
import java.util.stream.Stream;

/** The vocabulary taught during one break, plus authored words available as distractors. */
public record LessonTopic(String sceneId, String title, String language,
                          List<LessonWord> words, List<LessonWord> distractorPool) {
    public LessonTopic {
        sceneId = TutorText.required(sceneId, "Missing study-break scene.");
        title = TutorText.required(title, "Missing lesson title.");
        language = TutorText.required(language, "Missing lesson language.");
        words = List.copyOf(words);
        if (words.isEmpty() || words.size() > 10) throw new IllegalArgumentException("Expected 1 to 10 lesson words.");
        distractorPool = List.copyOf(distractorPool);
    }

    public List<LessonWord> quizWords() {
        return words.stream().flatMap(w -> w.quizPairs().stream()).distinct().toList();
    }

    List<LessonWord> optionWords() {
        return Stream.concat(quizWords().stream(), distractorPool.stream().flatMap(w -> w.quizPairs().stream()))
                .distinct().toList();
    }

    /** Resolve a response against the supplied vocabulary without inventing translations. */
    public LessonWord findPhrase(String phrase, String dialect) {
        String target = AiResponseParser.simplify(phrase);
        return optionWords().stream().filter(w -> w.dialect().equals(dialect)
                && AiResponseParser.simplify(w.text()).equals(target)).findFirst().orElse(null);
    }
}
