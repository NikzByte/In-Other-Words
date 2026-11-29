package learning;

import ai.AnswerCheckRequest;
import ai.ChatMessage;
import ai.LearningService;
import ai.LessonTopic;
import ai.LessonWord;
import ai.QuizQuestion;
import ai.TutorChatRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import story.StoryManager;

/** The tutor, quiz and review for one visit. This state never changes the storyline. */
public final class LearningSession {
    public enum Phase { TUTOR, LOADING_QUIZ, QUESTION, FEEDBACK, RESULTS }
    public static final int MAX_PLAYER_MESSAGES = 8;
    public static final int MAX_MESSAGE_LENGTH = AnswerCheckRequest.MAX_REPLY_LENGTH;
    private final LessonTopic topic;
    private final List<LessonWord> quizWords;
    private final List<ChatMessage> chat = new ArrayList<>();
    private final List<Boolean> results = new ArrayList<>();
    private List<QuizQuestion> quiz = List.of();
    private Phase phase = Phase.TUTOR;
    private int playerMessages, attempt, index, score;
    private String lastExplanation = "";
    private boolean quizUsedAi;

    public LearningSession(LessonTopic topic) {
        this.topic = Objects.requireNonNull(topic);
        quizWords = topic.quizWords();
    }
    public LessonTopic topic() { return topic; }
    public Phase phase() { return phase; }
    public List<ChatMessage> chat() { return List.copyOf(chat); }
    public boolean canSendMessage() { return phase == Phase.TUTOR && playerMessages < MAX_PLAYER_MESSAGES; }
    public int score() { return score; }
    public int questionNumber() { return index + 1; }
    public int quizSize() { return quiz.size(); }
    public List<QuizQuestion> questions() { return quiz; }
    public List<Boolean> results() { return List.copyOf(results); }
    public boolean lastCorrect() { return !results.isEmpty() && results.get(results.size() - 1); }
    public String lastExplanation() { return lastExplanation; }
    public boolean quizUsedAi() { return quizUsedAi; }

    private void require(Phase expected) {
        if (phase != expected) throw new IllegalStateException("Expected " + expected + ", currently " + phase);
    }

    public void addTutorMessage(String text) {
        require(Phase.TUTOR);
        chat.add(new ChatMessage(ChatMessage.Role.TUTOR, text));
    }

    /** Snapshot the history before appending the current player's turn. */
    public TutorChatRequest requestFor(String text) {
        require(Phase.TUTOR);
        return new TutorChatRequest(topic, chat, text);
    }

    public void addPlayerMessage(String text) {
        if (!canSendMessage()) throw new IllegalStateException("The tutor conversation is closed.");
        chat.add(new ChatMessage(ChatMessage.Role.PLAYER, text));
        playerMessages++;
    }

    public long startQuizLoading() {
        if (phase != Phase.TUTOR && phase != Phase.RESULTS) throw new IllegalStateException("Quiz already in progress.");
        phase = Phase.LOADING_QUIZ;
        return topic.sceneId().hashCode() * 31L + ++attempt;
    }

    public void quizReady(List<QuizQuestion> questions, boolean usedAi) {
        require(Phase.LOADING_QUIZ);
        if (questions.size() != LearningService.QUIZ_SIZE) throw new IllegalArgumentException("Expected five questions.");
        for (int i = 0; i < questions.size(); i++) {
            QuizQuestion.Type expected = i < 3 ? QuizQuestion.Type.MULTIPLE_CHOICE : QuizQuestion.Type.TYPED;
            if (questions.get(i).type() != expected) throw new IllegalArgumentException("Unexpected question order.");
        }
        quiz = List.copyOf(questions);
        quizUsedAi = usedAi;
        index = 0;
        score = 0;
        results.clear();
        lastExplanation = "";
        phase = Phase.QUESTION;
    }

    public QuizQuestion currentQuestion() {
        if (phase != Phase.QUESTION && phase != Phase.FEEDBACK) throw new IllegalStateException("No current question.");
        return quiz.get(index);
    }

    public void answerChoice(int choice) {
        require(Phase.QUESTION);
        QuizQuestion q = currentQuestion();
        if (q.type() != QuizQuestion.Type.MULTIPLE_CHOICE) throw new IllegalStateException("Expected a choice.");
        if (choice < 0 || choice >= q.options().size()) throw new IllegalArgumentException("Invalid choice.");
        boolean correct = q.isCorrectChoice(choice);
        String why = q.optionExplanations().get(choice);
        record(correct, correct ? why : "You chose “" + q.options().get(choice) + "”. " + why + " " + q.explanation());
    }

    public boolean typedMatchesExactly(String reply) {
        QuizQuestion q = currentQuestion();
        if (q.type() != QuizQuestion.Type.TYPED) throw new IllegalStateException("Expected a typed question.");
        String normalized = StoryManager.normalizeTyped(reply);
        return q.acceptedAnswers().stream().map(StoryManager::normalizeTyped).anyMatch(normalized::equalsIgnoreCase);
    }

    public LessonWord currentWord() {
        return wordFor(currentQuestion());
    }

    LessonWord wordFor(QuizQuestion question) {
        return quizWords.stream().filter(w -> w.text().equals(question.word())).findFirst().orElseThrow();
    }

    /** Identify a known different answer before an AI can override its authored meaning. */
    public LessonWord knownMismatch(String reply) {
        LessonWord target = currentWord();
        LessonWord other = topic.findPhrase(reply, target.dialect());
        if (other != null) return other.meaning().equalsIgnoreCase(target.meaning()) ? null : other;
        for (String dialect : topic.words().stream().map(LessonWord::dialect).distinct().toList()) {
            other = topic.findPhrase(reply, dialect);
            if (other != null) return other;
        }
        return null;
    }

    public void answerTyped(String reply, boolean correct, String aiFeedback) {
        require(Phase.QUESTION);
        QuizQuestion q = currentQuestion();
        if (q.type() != QuizQuestion.Type.TYPED) throw new IllegalStateException("Expected a typed question.");
        if (reply == null || reply.isBlank()) throw new IllegalArgumentException("Empty quiz answer.");
        String why = q.explanation();
        if (!correct) {
            LessonWord other = knownMismatch(reply);
            String correction = other != null ? "In " + other.dialect() + ", that means “" + other.meaning() + "”."
                    : aiFeedback == null ? "That response doesn't match the lesson phrase." : "AI tutor: " + aiFeedback;
            why = "Your answer: “" + reply + "”. " + correction + " " + why;
        } else if (aiFeedback != null) {
            why = "Accepted! AI tutor: " + aiFeedback + " " + why;
        }
        record(correct, why);
    }

    private void record(boolean correct, String why) {
        results.add(correct);
        if (correct) score++;
        lastExplanation = why;
        phase = Phase.FEEDBACK;
    }

    public void next() {
        require(Phase.FEEDBACK);
        if (index + 1 == quiz.size()) phase = Phase.RESULTS;
        else { index++; phase = Phase.QUESTION; }
    }
}
