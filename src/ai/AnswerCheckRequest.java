package ai;

import java.util.List;

/**
 * Everything the AI needs to judge one typed answer from a TYPED story node.
 *
 * @param question        the story prompt shown to the player, e.g. Write "What?" in Cebuano.
 * @param playerReply     what the player typed
 * @param acceptedAnswers the author's accepted answers from story.tsv (never empty)
 * @param language        the regional language being practised, e.g. Cebuano
 */
public record AnswerCheckRequest(String question, String playerReply,
        List<String> acceptedAnswers, String language) {

    public static final int MAX_REPLY_LENGTH = 200;

    public AnswerCheckRequest {
        question = TutorText.required(question, "Question must not be blank.");
        playerReply = TutorText.playerInput(TutorText.required(playerReply, "Player reply must not be blank."));
        acceptedAnswers = TutorText.answers(acceptedAnswers);
        language = TutorText.language(language);
    }
}
