package learning;

import ai.AiException;
import ai.AiTutor;
import ai.AiVerdict;
import ai.AnswerCheckRequest;
import ai.ChatMessage;
import ai.LearningService;
import ai.LessonTopic;
import ai.LessonWord;
import ai.OfflineQuizGenerator;
import ai.OfflineTutor;
import ai.OfflineTutorChat;
import ai.QuizQuestion;
import ai.QuizValidator;
import ai.TutorChatRequest;
import ai.TutorService;
import data.FileManager;
import data.GameProgress;
import story.StoryManager;
import story.StoryScript;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Offline regression checks for the library lessons. Uses a temporary save, never the player's. */
public final class LearningSmokeTest {
    private static int passed;
    private LearningSmokeTest() {}

    public static void main(String[] args) throws Exception {
        StoryScript script = StoryScript.load();
        topicChecks(script);
        LessonTopic topic = StudyTopics.topicFor(script, "J2-03");
        tutorChecks(topic);
        serviceChecks(topic);
        gradingChecks(script);
        completionChecks(script);
        persistenceChecks(script);
        System.out.println("Advanced Learning: " + passed + " checks passed.");
    }

    private static void check(String name, boolean ok) {
        if (!ok) throw new AssertionError("FAIL " + name);
        passed++;
    }

    private static void topicChecks(StoryScript script) {
        Map<String, String> flags = Map.of(
                "S1-04", "agyamanak marhay_na_aga salamat_kaayo",
                "J2-03", "ambot hala lagot unsa unsaon",
                "J3-S", "ganahan gimingaw kapoy pasayloa salamat_pagsulti",
                "I2-03", "ania apay kayat maysa pangngaasim",
                "I3-S", "agyamanak_unay ayayaten haan_nalaka kayat_agpili pakawanen",
                "N2-03", "aram dai igwa mayo oon",
                "N3-S", "aram dios_mabalos magayon maogma tabi");
        for (String scene : StudyTopics.STUDY_BREAK_SCENES) {
            Set<String> actual = StudyTopics.wordsFor(script, scene).stream().map(w -> w.flag().substring(8))
                    .collect(Collectors.toSet());
            check(scene + " taught flags", Set.of(flags.get(scene).split(" ")).equals(actual));
            LessonTopic topic = StudyTopics.topicFor(script, scene);
            for (int seed : List.of(1, 2, 42)) {
                var generator = new OfflineQuizGenerator(seed);
                List<QuizQuestion> questions = generator.generate(topic, 5);
                check(scene + " deterministic", questions.equals(generator.generate(topic, 5)));
                check(scene + " five valid questions", questions.size() == 5 && QuizValidator.keepValid(topic, questions).size() == 5);
                for (int i = 0; i < 5; i++) {
                    QuizQuestion q = questions.get(i);
                    check(scene + " format", i < 3 ? q.type() == QuizQuestion.Type.MULTIPLE_CHOICE
                            && new HashSet<>(q.options()).size() == 3 : q.type() == QuizQuestion.Type.TYPED);
                    check(scene + " authored usage explanation", q.explanation().contains(q.word())
                            && q.explanation().contains("”. "));
                }
            }
            System.out.println("  PASS  " + scene + " vocabulary, question formats and feedback");
        }
        String language = StudyTopics.topicFor(script, "S1-04").language();
        check("mixed lesson languages", Set.of(language.split(", | and ")).equals(Set.of("Cebuano", "Ilokano", "Central Bikol")));
        check("single dialect", StudyTopics.topicFor(script, "J2-03").language().equals("Cebuano"));
        try { StudyTopics.topicFor(script, "M01"); throw new AssertionError("Accepted a non-break scene"); }
        catch (IllegalArgumentException expected) { passed++; }
        check("shorthand is never a standalone answer", StudyTopics.topicFor(script, "J3-S").quizWords().stream()
                .noneMatch(w -> w.text().equals("kang Lola")));
        check("duplicate dictionary flags teach each pair once", StudyTopics.topicFor(script, "N2-03").quizWords().size() == 6);
        LessonTopic full = StudyTopics.topicFor(script, "J2-03");
        LessonTopic small = new LessonTopic("test", "One word", "Cebuano", full.words().subList(0, 1), full.distractorPool());
        check("one-word lesson fills five slots with authored distractors", new OfflineQuizGenerator(7).generate(small, 5).size() == 5);
    }

    private static void tutorChecks(LessonTopic topic) {
        OfflineTutorChat tutor = new OfflineTutorChat();
        LearningSession s = new LearningSession(topic);
        String hello = tutor.reply(s.requestFor(""));
        check("offline chat explains availability", hello.contains("unavailable") && !hello.contains(topic.words().get(0).text()));
        s.addTutorMessage(hello);
        for (int i = 0; i < 12; i++) {
            String message = i % 2 == 0 ? "Practice words" : "Can we talk about music?";
            var request = s.requestFor(message);
            s.addPlayerMessage(message);
            String response = tutor.reply(request);
            if (i % 2 == 0) {
                int word = (i / 2) % topic.words().size();
                check("saved practice advances only on request", response.startsWith("Saved word " + (word + 1) + "."));
            } else {
                check("topic change leaves offline practice without repeating the greeting", response.contains("unavailable") && !response.equals(hello));
            }
            s.addTutorMessage(response);
        }
        check("chat continues with bounded recent context", s.canSendMessage() && s.requestFor("more").history().size() == 17);
        TutorChatRequest longInput = new TutorChatRequest(topic, List.of(), "a".repeat(999) + "😀");
        check("input bounded at a complete character", longInput.playerMessage().length() == 999);
        check("detailed tutor answers fit", new ChatMessage(ChatMessage.Role.TUTOR, "word ".repeat(180)).text().length() > 800);
    }

    private static void serviceChecks(LessonTopic topic) {
        LearningService offline = new LearningService(new TutorService(new OfflineTutor()), null, null);
        var opening = new TutorChatRequest(topic, List.of(), "");
        check("no-key tutor works", !offline.isAiReady() && offline.tutorReply(opening).equals(new OfflineTutorChat().reply(opening)));
        var base = offline.buildQuiz(topic, 42);
        check("no-key quiz works", !base.usedAi() && base.questions().size() == 5);

        TutorService toggle = new TutorService(new AiTutor() {
            @Override public boolean isAvailable() { return true; }
            @Override public AiVerdict check(AnswerCheckRequest r) { return new AiVerdict(AiVerdict.Result.CLOSE, "Check the ending."); }
        });
        var service = new LearningService(toggle, request -> "Practice reply",
                (lesson, count) -> List.of(base.questions().get(1), base.questions().get(4)));
        var mix = service.buildQuiz(topic, 42);
        check("partial quiz filled, no duplicate slots", mix.usedAi() && mix.questions().size() == 5
                && QuizValidator.keepValid(topic, mix.questions()).size() == 5);
        check("typed near-miss uses provider", service.checkTyped(base.questions().get(3), "near miss", topic.language())
                .orElseThrow().isClose());
        toggle.setEnabled(false);
        check("settings disable all online practice", !service.buildQuiz(topic, 42).usedAi()
                && service.tutorReply(opening).equals(offline.tutorReply(opening))
                && service.checkTyped(base.questions().get(3), "x", topic.language()).isEmpty());
        toggle.setEnabled(true);
        var outage = new LearningService(toggle, r -> { throw new AiException("simulated timeout"); },
                (lesson, count) -> { throw new AiException("simulated quota"); });
        check("chat and quiz fall back on failure", outage.tutorReply(opening).equals(offline.tutorReply(opening))
                && outage.buildQuiz(topic, 42).equals(base));
        QuizQuestion mc = base.questions().get(0);
        QuizQuestion wrongPair = new QuizQuestion(mc.type(), mc.word(), mc.prompt(), mc.options(),
                (mc.correctIndex() + 1) % 3, List.of(), mc.explanation(), mc.optionExplanations());
        QuizQuestion typed = base.questions().get(3);
        QuizQuestion fake = new QuizQuestion(typed.type(), typed.word(), typed.prompt(), List.of(),
                -1, List.of("Kumusta ka"), typed.explanation(), List.of());
        QuizQuestion wrongPrompt = new QuizQuestion(typed.type(), typed.word(), "Translate something else.", List.of(),
                -1, typed.acceptedAnswers(), typed.explanation(), List.of());
        QuizQuestion unknown = new QuizQuestion(typed.type(), "banana", typed.prompt(), List.of(),
                -1, List.of("banana"), typed.explanation(), List.of());
        check("invalid pairs, unknown words and mismatched prompts rejected",
                QuizValidator.keepValid(topic, List.of(wrongPair, fake, wrongPrompt, unknown)).isEmpty());
    }

    private static void gradingChecks(StoryScript script) {
        for (String scene : StudyTopics.STUDY_BREAK_SCENES) {
            LessonTopic topic = StudyTopics.topicFor(script, scene);
            LearningSession s = new LearningSession(topic);
            try { s.answerChoice(0); throw new AssertionError("Graded an answer during tutor chat"); }
            catch (IllegalStateException expected) { passed++; }
            for (int expected : List.of(3, 0, 5)) {
                long seed = s.startQuizLoading();
                List<QuizQuestion> quiz = new OfflineQuizGenerator(seed).generate(topic, 5);
                s.quizReady(quiz, false);
                for (int i = 0; i < 5; i++) {
                    QuizQuestion q = s.currentQuestion();
                    boolean correct = i < expected;
                    if (i < 3) {
                        int choice = correct ? q.correctIndex() : (q.correctIndex() + 1) % 3;
                        s.answerChoice(choice);
                        check("choice-specific reason", s.lastExplanation().contains(q.optionExplanations().get(choice)));
                    } else {
                        String answer = correct ? "  " + q.correctAnswerText().toUpperCase(java.util.Locale.ROOT) + "! "
                                : topic.quizWords().stream().filter(w -> !w.text().equals(q.word())).findFirst().orElseThrow().text();
                        check("normalized typed score", s.typedMatchesExactly(answer) == correct);
                        s.answerTyped(answer.strip(), correct, null);
                        check("wrong typed answer explained", correct || s.lastExplanation().contains("that means"));
                    }
                    check("result and rationale before advancing", s.phase() == LearningSession.Phase.FEEDBACK
                            && s.lastCorrect() == correct && s.lastExplanation().contains(q.explanation()));
                    s.next();
                }
                check("review and score after retry", s.phase() == LearningSession.Phase.RESULTS && s.score() == expected
                        && s.results().size() == 5 && s.results().stream().filter(Boolean::booleanValue).count() == expected);
            }
        }
    }

    private static void completionChecks(StoryScript script) {
        for (String scene : StudyTopics.STUDY_BREAK_SCENES) {
            GameProgress saved = new GameProgress();
            saved.setCurrentStage(script.scene(scene).stage());
            saved.setSelectedPartner(switch (scene.charAt(0)) {
                case 'J' -> "Jessa";
                case 'I' -> "Inna";
                case 'N' -> "Nikka";
                default -> "";
            });
            saved.setStoryValue("version", StoryManager.VERSION);
            saved.setStoryValue("node", scene + ".0");
            GameProgress progress = new GameProgress();
            StoryManager story = new StoryManager(script, progress);
            story.load(saved);
            check(scene + " older save opens without an offer", !story.consumeSceneTransition() && story.consumeLeftScene().isEmpty());
            finishBreak(story, scene);
            check(scene + " unlocks on completion", !story.current().scene.equals(scene)
                    && story.consumeSceneTransition() && StudyTopics.offerOnce(progress, story.consumeLeftScene())
                    && StudyTopics.wasOffered(progress, scene) && story.consumeLeftScene().isEmpty());
        }
    }

    private static void finishBreak(StoryManager story, String scene) {
        for (int i = 0; i < 60 && story.current().scene.equals(scene); i++) {
            var node = story.current();
            switch (node.kind) {
                case "QUIZ" -> story.choose(Integer.parseInt(node.answers));
                case "CHOICE" -> story.choose(2);
                case "TYPED" -> story.submit(node.answers.split("\\|")[0]);
                default -> { }
            }
            story.advance();
        }
    }

    private static void persistenceChecks(StoryScript script) throws Exception {
        GameProgress progress = new GameProgress();
        StoryManager story = new StoryManager(script, progress);
        story.start();
        // Start a normal Journal study break, complete it, and return to the original story node.
        String originalNode = story.current().id;
        story.startPractice(false);
        check("entering practice does not finish a break", story.consumeLeftScene().isEmpty());
        finishBreak(story, "S1-04");
        check("one completion, original story resumes", story.current().id.equals(originalNode)
                && story.consumeLeftScene().equals("S1-04") && story.consumeLeftScene().isEmpty());
        Map<String, String> before = progress.getStoryState();
        int affection = progress.getAffectionScore();
        check("offer once", StudyTopics.offerOnce(progress, "S1-04") && !StudyTopics.offerOnce(progress, "S1-04")
                && !StudyTopics.offerOnce(progress, "M01"));
        StudyTopics.recordResult(progress, "S1-04", 3);
        StudyTopics.recordResult(progress, "S1-04", 2);
        Map<String, String> after = progress.getStoryState();
        after.keySet().removeAll(Set.of("advanced.offered.S1-04", "advanced.best.S1-04", "advanced.done.S1-04"));
        check("only practice keys change", before.equals(after) && progress.getAffectionScore() == affection);
        Path dir = Files.createTempDirectory("ioow-learning-save-");
        try {
            FileManager files = new FileManager(dir, progress);
            files.saveProgress(progress);
            GameProgress loaded = files.loadProgress();
            story.load(loaded);
            check("save/load preserves best score and unlock", StudyTopics.bestScoreLabel(progress, "S1-04").equals(" (best 3/5)")
                    && StudyTopics.wasOffered(progress, "S1-04") && story.current().id.equals(originalNode)
                    && story.consumeLeftScene().isEmpty());
        } finally {
            Files.deleteIfExists(dir.resolve("progress.properties"));
            Files.deleteIfExists(dir);
        }
    }
}
