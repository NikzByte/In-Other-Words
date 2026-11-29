package ai;

import java.util.List;

/** An optional draft answer and the story author's guidance for one typed question. */
public record HintRequest(String question, String playerAttempt, List<String> acceptedAnswers,
                          String language, String authoredHint) {
    public HintRequest {
        question = TutorText.required(question, "Question must not be blank.");
        playerAttempt = TutorText.playerInput(playerAttempt);
        acceptedAnswers = TutorText.answers(acceptedAnswers);
        language = TutorText.language(language);
        authoredHint = authoredHint == null ? "" : authoredHint.strip();
        if (AiResponseParser.revealsHintAnswer(authoredHint, acceptedAnswers)) {
            authoredHint = "Think back to how the phrase was used in the conversation.";
        }
    }
}
