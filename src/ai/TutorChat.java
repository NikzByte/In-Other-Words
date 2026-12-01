package ai;

/** A neutral practice tutor. Implementations may use the network. */
public interface TutorChat {
    String reply(TutorChatRequest request) throws AiException;
}
