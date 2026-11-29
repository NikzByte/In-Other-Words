package ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Random;

/** Creates a reproducible quiz using only authored vocabulary and its usage cues. */
public final class OfflineQuizGenerator implements QuizGenerator {
    private final long seed;
    public OfflineQuizGenerator(long seed) { this.seed = seed; }

    @Override public List<QuizQuestion> generate(LessonTopic topic, int count) {
        Random random = new Random(seed);
        List<LessonWord> words = new ArrayList<>(topic.quizWords());
        if (words.isEmpty()) throw new IllegalArgumentException("No complete quiz phrases in " + topic.sceneId());
        Collections.shuffle(words, random);
        List<QuizQuestion> quiz = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            LessonWord target = words.get(i % words.size());
            quiz.add(i < 3 ? multipleChoice(target, topic, random) : QuizQuestion.typed(target));
        }
        return List.copyOf(quiz);
    }

    private static QuizQuestion multipleChoice(LessonWord target, LessonTopic topic, Random random) {
        List<LessonWord> candidates = new ArrayList<>(topic.optionWords());
        Collections.shuffle(candidates, random);
        // Use the lesson and the target dialect first. Other dialects only fill a sparse pool.
        List<LessonWord> lesson = topic.quizWords();
        candidates.sort(java.util.Comparator.comparing(w -> !w.dialect().equals(target.dialect()) && !lesson.contains(w)));
        var distinct = new LinkedHashMap<String, LessonWord>();
        String correct = AiResponseParser.simplify(target.meaning());
        for (LessonWord w : candidates) {
            String meaning = AiResponseParser.simplify(w.meaning());
            if (!meaning.equals(correct) && !w.text().equalsIgnoreCase(target.text())) distinct.putIfAbsent(meaning, w);
            if (distinct.size() == 2) break;
        }
        if (distinct.size() < 2) throw new IllegalArgumentException("Missing distractors for " + target.text());
        List<LessonWord> choices = new ArrayList<>(distinct.values());
        choices.add(target);
        Collections.shuffle(choices, random);
        return QuizQuestion.choice(target, choices);
    }
}
