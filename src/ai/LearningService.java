package ai;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/** Runs optional online practice with an authored, offline fallback for every operation. */
public final class LearningService {
    public static final int QUIZ_SIZE = 5;
    public record QuizBuild(List<QuizQuestion> questions, boolean usedAi) {
        public QuizBuild { questions = List.copyOf(questions); }
    }

    private final TutorService tutorService;
    private final TutorChat aiChat;
    private final QuizGenerator aiQuiz;
    private final OfflineTutorChat offlineChat = new OfflineTutorChat();
    private volatile String lastProblem = "";

    public LearningService(TutorService tutorService, TutorChat aiChat, QuizGenerator aiQuiz) {
        this.tutorService = Objects.requireNonNull(tutorService);
        this.aiChat = aiChat;
        this.aiQuiz = aiQuiz;
    }

    public static LearningService fromEnvironment(TutorService tutor) {
        try {
            AiConfig chat = AiConfig.fromEnvironment(Duration.ofSeconds(12));
            if (chat.hasApiKey()) {
                AiConfig quiz = AiConfig.fromEnvironment(Duration.ofSeconds(20));
                return new LearningService(tutor, new GeminiTutorChat(new GeminiClient(chat)),
                        new GeminiQuizGenerator(new GeminiClient(quiz)));
            }
        } catch (RuntimeException error) {
            System.err.println("Advanced Learning will use the offline lessons.");
        }
        return new LearningService(tutor, null, null);
    }

    public boolean isAiReady() { return tutorService.isReady() && aiChat != null; }
    public String getLastProblem() { return lastProblem; }

    public String tutorReply(TutorChatRequest request) {
        if (isAiReady()) {
            try {
                String text = new ChatMessage(ChatMessage.Role.TUTOR, aiChat.reply(request)).text();
                lastProblem = "";
                return text;
            } catch (AiException | RuntimeException error) {
                recordFailure(error);
            }
        }
        return offlineChat.reply(request);
    }

    public QuizBuild buildQuiz(LessonTopic topic, long seed) {
        List<QuizQuestion> offline = new OfflineQuizGenerator(seed).generate(topic, QUIZ_SIZE);
        if (isAiReady() && aiQuiz != null) {
            try {
                List<LessonWord> order = new ArrayList<>(topic.words());
                Collections.shuffle(order, new Random(seed));
                LessonTopic shuffled = new LessonTopic(topic.sceneId(), topic.title(), topic.language(), order, topic.distractorPool());
                List<QuizQuestion> valid = QuizValidator.keepValid(topic, aiQuiz.generate(shuffled, QUIZ_SIZE));
                if (valid.isEmpty()) throw new AiException("No grounded quiz questions.");
                List<QuizQuestion> combined = new ArrayList<>();
                for (QuizQuestion.Type type : QuizQuestion.Type.values()) {
                    int count = type == QuizQuestion.Type.MULTIPLE_CHOICE ? 3 : 2;
                    List<QuizQuestion> group = new ArrayList<>(valid.stream().filter(q -> q.type() == type).toList());
                    List<QuizQuestion> fallback = offline.stream().filter(q -> q.type() == type).toList();
                    for (QuizQuestion q : fallback) {
                        if (group.size() == count) break;
                        if (group.stream().noneMatch(item -> item.word().equals(q.word()))) group.add(q);
                    }
                    // A very small topic can intentionally revisit the same word.
                    while (group.size() < count) group.add(fallback.get(group.size()));
                    combined.addAll(group);
                }
                lastProblem = "";
                return new QuizBuild(combined, true);
            } catch (AiException | RuntimeException error) {
                recordFailure(error);
            }
        }
        return new QuizBuild(offline, false);
    }

    public Optional<AiVerdict> checkTyped(QuizQuestion question, String reply, String language) {
        if (!isAiReady() || question.type() != QuizQuestion.Type.TYPED || reply == null || reply.isBlank()) {
            return Optional.empty();
        }
        return tutorService.tryCheck(new AnswerCheckRequest(question.prompt(), reply, question.acceptedAnswers(), language));
    }

    private void recordFailure(Exception error) {
        lastProblem = error.getMessage() == null ? "Unavailable." : error.getMessage();
        System.err.println("Advanced Learning using offline content: " + lastProblem);
    }
}
