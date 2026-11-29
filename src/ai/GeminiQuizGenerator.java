package ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Gemini selects vocabulary and distractors. Java resolves every selection against the lesson. */
public final class GeminiQuizGenerator implements QuizGenerator {
    private final GeminiClient client;
    public GeminiQuizGenerator(GeminiClient client) { this.client = Objects.requireNonNull(client); }

    @Override public List<QuizQuestion> generate(LessonTopic topic, int count) throws AiException {
        String raw = client.generate(PromptBuilder.quizSystemInstruction(), PromptBuilder.quizUserMessage(topic, count),
                1500, true);
        return parse(raw, topic);
    }

    static List<QuizQuestion> parse(String raw, LessonTopic topic) throws AiException {
        Object json;
        try { json = MiniJson.parse(raw); }
        catch (IllegalArgumentException e) { throw new AiException("The quiz reply was not valid JSON.", e); }
        if (!(MiniJson.get(json, "questions") instanceof List<?> list)) throw new AiException("Missing questions.");
        List<QuizQuestion> quiz = new ArrayList<>();
        for (Object item : list) {
            if (!(MiniJson.get(item, "word") instanceof String phrase)) continue;
            LessonWord word = QuizValidator.target(topic, phrase);
            if (word == null) continue;
            Object type = MiniJson.get(item, "type");
            if ("TYPED".equals(type)) {
                if (List.of(word.text()).equals(MiniJson.get(item, "acceptedAnswers"))) quiz.add(QuizQuestion.typed(word));
            } else if ("MULTIPLE_CHOICE".equals(type)
                    && MiniJson.get(item, "correctIndex") instanceof Number number
                    && number.doubleValue() == number.intValue()
                    && MiniJson.get(item, "options") instanceof List<?> options && options.size() == 3
                    && options.stream().allMatch(String.class::isInstance)) {
                QuizQuestion q = QuizValidator.fromChoices(topic, word,
                        options.stream().map(String.class::cast).toList(), number.intValue());
                if (q != null) quiz.add(q);
            }
        }
        List<QuizQuestion> valid = QuizValidator.keepValid(topic, quiz);
        if (valid.isEmpty()) throw new AiException("The AI quiz had no valid questions.");
        return valid;
    }
}
