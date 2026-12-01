package ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Binds the prompt, graded answer and each explanation to the very same authored pair. */
public final class QuizValidator {
    private QuizValidator() {}

    static LessonWord target(LessonTopic topic, String phrase) {
        return topic.quizWords().stream().filter(w -> w.text().equalsIgnoreCase(phrase)).findFirst().orElse(null);
    }

    static QuizQuestion fromChoices(LessonTopic topic, LessonWord target, List<String> choices, int correct) {
        if (choices.size() != 3 || correct < 0 || correct >= 3
                || !target.meaning().equalsIgnoreCase(choices.get(correct))) return null;
        List<LessonWord> sources = topic.optionWords();
        List<LessonWord> options = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (int i = 0; i < choices.size(); i++) {
            String meaning = choices.get(i);
            if (!used.add(AiResponseParser.simplify(meaning))) return null;
            LessonWord match = target;
            if (i != correct) {
                match = sources.stream().filter(w -> w.meaning().equalsIgnoreCase(meaning)
                        && !w.text().equalsIgnoreCase(target.text()))
                        .min(java.util.Comparator.comparing(w -> !w.dialect().equals(target.dialect()))).orElse(null);
                if (match == null) return null;
            }
            options.add(match);
        }
        return QuizQuestion.choice(target, options);
    }

    public static List<QuizQuestion> keepValid(LessonTopic topic, List<QuizQuestion> questions) {
        List<QuizQuestion> result = new ArrayList<>();
        Set<String> used = new HashSet<>();
        int choices = 0, typed = 0;
        for (QuizQuestion q : questions) {
            if (q == null || q.explanation().contains("http")) continue;
            LessonWord word = target(topic, q.word());
            if (word == null) continue;
            QuizQuestion grounded;
            if (q.type() == QuizQuestion.Type.MULTIPLE_CHOICE) {
                if (choices == 3) continue;
                grounded = fromChoices(topic, word, q.options(), q.correctIndex());
            } else {
                if (typed == 2 || !q.acceptedAnswers().stream().allMatch(word.text()::equalsIgnoreCase)) continue;
                grounded = QuizQuestion.typed(word);
            }
            if (grounded == null || !grounded.prompt().equals(q.prompt())
                    || !used.add(q.type() + ":" + word.text())) continue;
            result.add(grounded);
            if (q.type() == QuizQuestion.Type.TYPED) typed++; else choices++;
        }
        return List.copyOf(result);
    }
}
