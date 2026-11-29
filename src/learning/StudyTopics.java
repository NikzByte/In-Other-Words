package learning;

import ai.LearningService;
import ai.LessonTopic;
import ai.LessonWord;
import data.GameProgress;
import story.StoryScript;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Resolves a completed library scene to its authored vocabulary and journal entry. */
public final class StudyTopics {
    public static final List<String> STUDY_BREAK_SCENES = List.of("S1-04", "J2-03", "J3-S", "I2-03", "I3-S", "N2-03", "N3-S");
    private StudyTopics() {}

    public static boolean isStudyBreak(String sceneId) {
        return sceneId != null && STUDY_BREAK_SCENES.contains(sceneId);
    }

    public static List<StoryScript.Word> wordsFor(StoryScript script, String sceneId) {
        Set<StoryScript.Word> words = new LinkedHashSet<>();
        for (StoryScript.Node node : script.nodes()) {
            if (!node.scene.equals(sceneId)) continue;
            addWords(script, node.effects, words);
            for (StoryScript.Option option : node.options) addWords(script, option.effects(), words);
        }
        return List.copyOf(words);
    }

    private static void addWords(StoryScript script, String effects, Set<StoryScript.Word> words) {
        for (String effect : effects.split(";")) {
            if (!effect.startsWith("learn:")) continue;
            StoryScript.Word word = script.word(effect.substring(6));
            if (word != null) words.add(word);
        }
    }

    private static LessonWord lessonWord(StoryScript.Word word) {
        return new LessonWord(word.text(), word.meaning(), word.dialect());
    }

    public static LessonTopic topicFor(StoryScript script, String sceneId) {
        if (!isStudyBreak(sceneId)) throw new IllegalArgumentException("Unknown study break: " + sceneId);
        List<LessonWord> words = wordsFor(script, sceneId).stream().map(StudyTopics::lessonWord).distinct().toList();
        if (words.isEmpty()) throw new IllegalArgumentException("No vocabulary in " + sceneId);
        List<String> dialects = words.stream().map(LessonWord::dialect).distinct().toList();
        String language = dialects.size() == 1 ? dialects.get(0)
                : String.join(", ", dialects.subList(0, dialects.size() - 1)) + " and " + dialects.get(dialects.size() - 1);
        List<LessonWord> pool = script.words().stream().map(StudyTopics::lessonWord)
                .filter(w -> dialects.contains(w.dialect()) && !words.contains(w)).distinct().limit(12).toList();
        return new LessonTopic(sceneId, script.scene(sceneId).title(), language, words, pool);
    }

    public static boolean wasOffered(GameProgress progress, String sceneId) {
        return "true".equals(progress.getStoryValue("advanced.offered." + sceneId));
    }

    public static boolean offerOnce(GameProgress progress, String sceneId) {
        if (!isStudyBreak(sceneId) || wasOffered(progress, sceneId)) return false;
        progress.setStoryValue("advanced.offered." + sceneId, "true");
        return true;
    }

    public static String bestScoreLabel(GameProgress progress, String sceneId) {
        String best = progress.getStoryValue("advanced.best." + sceneId);
        return best.isEmpty() ? "" : " (best " + best + "/" + LearningService.QUIZ_SIZE + ")";
    }

    public static void recordResult(GameProgress progress, String sceneId, int score) {
        if (!isStudyBreak(sceneId) || score < 0 || score > LearningService.QUIZ_SIZE) {
            throw new IllegalArgumentException("Invalid study-break result.");
        }
        String key = "advanced.best." + sceneId;
        String previous = progress.getStoryValue(key);
        int best = previous.matches("[0-5]") ? Integer.parseInt(previous) : 0;
        progress.setStoryValue(key, Integer.toString(Math.max(best, score)));
        progress.setStoryValue("advanced.done." + sceneId, "true");
    }
}
