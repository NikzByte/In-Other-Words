package ai;

import java.util.List;

/** Builds vocabulary questions; a provider may return a partial set for offline completion. */
public interface QuizGenerator {
    List<QuizQuestion> generate(LessonTopic topic, int count) throws AiException;
}
