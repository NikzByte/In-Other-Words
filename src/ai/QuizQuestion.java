package ai;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** A graded practice question with feedback for its target and each possible choice. */
public record QuizQuestion(Type type, String word, String prompt, List<String> options,
                          int correctIndex, List<String> acceptedAnswers,
                          String explanation, List<String> optionExplanations) {
    public enum Type { MULTIPLE_CHOICE, TYPED }

    public QuizQuestion {
        Objects.requireNonNull(type, "Missing quiz type.");
        word = TutorText.required(word, "Missing quiz word.");
        prompt = TutorText.required(prompt, "Missing question.");
        explanation = TutorText.required(explanation, "Missing explanation.");
        if (explanation.length() > 300) throw new IllegalArgumentException("Explanation too long.");
        options = items(options);
        acceptedAnswers = items(acceptedAnswers);
        optionExplanations = items(optionExplanations);
        if (type == Type.MULTIPLE_CHOICE) {
            if (options.size() != 3 || correctIndex < 0 || correctIndex >= 3 || !acceptedAnswers.isEmpty()
                    || optionExplanations.size() != 3
                    || options.stream().map(s -> s.toLowerCase(Locale.ROOT)).distinct().count() != 3) {
                throw new IllegalArgumentException("Expected three distinct choices and their explanations.");
            }
        } else if (acceptedAnswers.isEmpty() || acceptedAnswers.size() > 5 || !options.isEmpty()
                || correctIndex != -1 || !optionExplanations.isEmpty()) {
            throw new IllegalArgumentException("Expected a typed question with 1 to 5 accepted answers.");
        }
    }

    private static List<String> items(List<String> values) {
        if (values == null) throw new IllegalArgumentException("Missing question fields.");
        return values.stream().map(s -> TutorText.required(s, "Empty question field.")).toList();
    }

    public boolean isCorrectChoice(int i) { return type == Type.MULTIPLE_CHOICE && i == correctIndex; }
    public String correctAnswerText() {
        return type == Type.MULTIPLE_CHOICE ? options.get(correctIndex) : acceptedAnswers.get(0);
    }

    static QuizQuestion typed(LessonWord word) {
        return new QuizQuestion(Type.TYPED, word.text(),
                "Type the " + word.dialect() + " for “" + word.meaning() + "”.",
                List.of(), -1, List.of(word.text()), word.explanation(), List.of());
    }

    static QuizQuestion choice(LessonWord word, List<LessonWord> options) {
        return new QuizQuestion(Type.MULTIPLE_CHOICE, word.text(),
                "What does “" + word.text() + "” mean in " + word.dialect() + "?",
                options.stream().map(LessonWord::meaning).toList(), options.indexOf(word), List.of(),
                word.explanation(), options.stream().map(w -> w.equals(word) ? word.explanation()
                        : "“" + w.meaning() + "” is the meaning of “" + w.text() + "” in " + w.dialect() + ".").toList());
    }
}
