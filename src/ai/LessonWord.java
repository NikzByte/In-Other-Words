package ai;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

/** An authored vocabulary entry. Only complete phrase/meaning pairs can become quiz answers. */
public record LessonWord(String text, String meaning, String dialect) {
    // These dictionary rows list independent, aligned phrases. Other slash entries may use shorthand.
    private static final Set<String> PAIRED_ENTRIES = Set.of(
            "Kita / kami", "Kaon ta! / Mokaon mi", "Gutom / Gigutom ko", "Agyamanak / apo",
            "Datayo / dakami", "Ania / Apay", "Ading / manang", "Ano / siisay / sain / taano",
            "Oon / dai", "Igwa / mayo", "Aram ko / dai ko aram", "Pira? / Pira ini?",
            "Taga-sain ka? / Taga-Naga ako");

    public LessonWord {
        text = TutorText.required(text, "A lesson word needs text.");
        meaning = TutorText.required(meaning, "A lesson word needs a meaning.");
        dialect = TutorText.required(dialect, "A lesson word needs a dialect.");
    }

    public List<String> textParts() { return parts(text); }
    public List<String> meaningParts() { return parts(meaning); }

    private static List<String> parts(String field) {
        return Arrays.stream(field.split("\\s*/\\s*")).filter(s -> !s.isBlank()).toList();
    }

    public List<LessonWord> quizPairs() {
        if (!text.contains("/") && !meaning.contains("/")) return List.of(this);
        List<String> phrases = textParts();
        List<String> meanings = meaningParts();
        if (phrases.size() != meanings.size()) return List.of();
        // "kang Lola" continues the preceding verb; it is not the entire answer for "I miss Lola".
        if (text.equals("Gimingaw ko nimo / kang Lola")) {
            return List.of(new LessonWord(phrases.get(0), meanings.get(0), dialect));
        }
        if (!PAIRED_ENTRIES.contains(text)) return List.of();
        return IntStream.range(0, phrases.size())
                .mapToObj(i -> new LessonWord(phrases.get(i), meanings.get(i), dialect)).toList();
    }

    /** A usage cue for the standalone meanings taught in the seven library breaks. */
    public String explanation() {
        String cue = switch (meaning) {
            case "thank you very much" -> "Use this when you want to emphasize how grateful you are.";
            case "thank you", "thank you (sincere)" -> "Use it to acknowledge something someone has done for you.";
            case "respect marker" -> "It adds respect when you address someone.";
            case "good morning" -> "The time of day matters here. This greeting fits a morning meeting.";
            case "what?", "what" -> "Use this question word to ask someone to identify something.";
            case "why" -> "The speaker is asking for a reason.";
            case "exclamation of alarm" -> "It expresses a startled reaction when something happens.";
            case "I don't know" -> "The speaker is saying they lack the information being asked for.";
            case "I know" -> "The speaker is saying they already have the information.";
            case "what do I do about this?" -> "The speaker is asking what action to take in this situation.";
            case "you're in trouble!" -> "It warns the person being addressed about a consequence.";
            case "tired" -> "It describes how someone feels after using up their energy.";
            case "forgive me" -> "The speaker is asking the other person for forgiveness.";
            case "thank you for telling me" -> "The thanks are specifically for sharing something.";
            case "I like you", "I love you" -> "The speaker is expressing a feeling toward the listener.";
            case "I miss you" -> "The person the speaker misses is the person they are addressing.";
            case "please" -> "This word makes a request polite.";
            case "one to five" -> "The words give the counting sequence in order.";
            case "why does it have to be like this?" -> "The speaker is asking why a situation is the way it is.";
            case "what do you want?" -> "The question asks the listener to say what they want.";
            case "it's not easy" -> "The negative wording tells us the task is difficult.";
            case "I want to choose" -> "The speaker wants to make the decision personally.";
            case "yes" -> "It answers a question affirmatively.";
            case "no; not" -> "Use this for a negative answer or to negate a statement.";
            case "there is" -> "It tells the listener that something is present.";
            case "none" -> "It tells the listener that something is absent.";
            case "beautiful" -> "Use it to describe something you find beautiful.";
            case "I'm happy" -> "The speaker is describing their own happy mood.";
            case "excuse me; with respect" -> "It lets the speaker address someone politely.";
            default -> "";
        };
        String translation = "In " + dialect + ", “" + text + "” means “" + meaning + "”.";
        return cue.isEmpty() ? translation : translation + " " + cue;
    }
}
