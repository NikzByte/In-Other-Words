package learning;

import ai.AiVerdict;
import ai.ChatMessage;
import ai.LearningService;
import ai.LessonWord;
import ai.QuizQuestion;
import ai.TutorChatRequest;
import data.GameProgress;
import story.StoryScript;
import story.StoryView;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/** The library practice screen. All session and Swing mutations occur on the event thread. */
public final class LearningView extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final Color INK = new Color(0x2B193D), CREAM = new Color(0xF6E9C7),
            PINK = new Color(0xFFB2C2), YELLOW = new Color(0xF2DEA5), PLUM = new Color(110, 30, 58),
            GREEN = new Color(0x2E7D4F), RED = new Color(0xB3261E);
    private static final Font BODY = new Font("SansSerif", Font.PLAIN, 16);
    private static final Font BOLD = BODY.deriveFont(Font.BOLD);
    private static final Font TITLE = new Font("Georgia", Font.BOLD, 21);
    private record Hit(Rectangle box, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();
    private final JTextField input = new JTextField();
    private final StoryScript script;
    private final GameProgress progress;
    private final LearningService service;
    private final Consumer<String> action;
    private LearningSession session;
    private SwingWorker<?, ?> pending;
    private int generation;
    private int chatScrollLines;

    public LearningView(StoryScript script, GameProgress progress, LearningService service, Consumer<String> action) {
        this.script = Objects.requireNonNull(script);
        this.progress = Objects.requireNonNull(progress);
        this.service = Objects.requireNonNull(service);
        this.action = Objects.requireNonNull(action);
        setLayout(null);
        setFocusable(true);
        setOpaque(true);
        setBackground(CREAM);
        input.setFont(BODY.deriveFont(18f));
        input.setForeground(INK);
        input.setBackground(Color.WHITE);
        input.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(INK, 2),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        input.getAccessibleContext().setAccessibleName("Practice response");
        ((AbstractDocument) input.getDocument()).setDocumentFilter(new InputLimit());
        input.addActionListener(e -> send());
        input.setVisible(false);
        add(input);
        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                int x = e.getX() * 960 / Math.max(1, getWidth());
                int y = e.getY() * 576 / Math.max(1, getHeight());
                for (Hit hit : List.copyOf(hits)) {
                    if (hit.box().contains(x, y)) { hit.action().run(); return; }
                }
            }
        });
        addMouseWheelListener(e -> {
            if (session == null || session.phase() != LearningSession.Phase.TUTOR) return;
            chatScrollLines = Math.max(0, chatScrollLines - e.getWheelRotation() * 3);
            repaint();
        });
        bind("ESCAPE", WHEN_IN_FOCUSED_WINDOW, this::requestExit);
        bind("ENTER", WHEN_FOCUSED, () -> {
            if (session.phase() == LearningSession.Phase.FEEDBACK) next();
            else if (session.phase() == LearningSession.Phase.RESULTS) requestExit();
        });
        for (int i = 0; i < 3; i++) {
            int choice = i;
            bind(Integer.toString(i + 1), WHEN_FOCUSED, () -> choose(choice));
        }
    }

    private final class InputLimit extends DocumentFilter {
        @Override public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                throws BadLocationException {
            replace(fb, offset, 0, text, attrs);
        }
        @Override public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            String value = text == null ? "" : text;
            int limit = session != null && session.phase() == LearningSession.Phase.TUTOR
                    ? ChatMessage.MAX_PLAYER_LENGTH : LearningSession.MAX_MESSAGE_LENGTH;
            int room = limit - fb.getDocument().getLength() + length;
            int end = Math.max(0, Math.min(room, value.length()));
            if (end > 0 && end < value.length() && Character.isHighSurrogate(value.charAt(end - 1))) end--;
            fb.replace(offset, length, value.substring(0, end), attrs);
        }
    }

    private void bind(String key, int scope, Runnable action) {
        getInputMap(scope).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) {
                if (isVisible() && session != null) action.run();
            }
        });
    }

    public void start(String sceneId) {
        cancelPending();
        chatScrollLines = 0;
        session = new LearningSession(StudyTopics.topicFor(script, sceneId));
        input.setText("");
        session.addTutorMessage(service.isAiReady() ? "Hi there! I'm glad you stopped by. How's your day going?"
                : service.tutorReply(session.requestFor("")));
        refreshControls();
    }

    public boolean isBusy() { return pending != null; }

    private void cancelPending() {
        generation++;
        if (pending != null) {
            pending.cancel(true);
            pending = null;
        }
    }

    private <T> void run(Supplier<T> work, Consumer<T> onDone) {
        int version = generation;
        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override protected T doInBackground() { return work.get(); }
            @Override protected void done() {
                if (version != generation || pending != this) return;
                pending = null;
                try {
                    onDone.accept(get());
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    requestExit();
                } catch (java.util.concurrent.ExecutionException error) {
                    // Network failures are handled by LearningService. A broken local lesson is recoverable by leaving.
                    System.err.println("Could not open practice lesson: " + error.getCause().getClass().getSimpleName());
                    leave();
                    return;
                }
                refreshControls();
            }
        };
        pending = worker;
        refreshControls();
        worker.execute();
    }

    private void askTutor(TutorChatRequest request) {
        run(() -> service.tutorReply(request), reply -> {
            chatScrollLines = 0;
            session.addTutorMessage(reply);
        });
    }

    private void send() {
        if (isBusy() || !input.isVisible() || !input.isEnabled()) return;
        String text = input.getText().strip();
        if (text.isEmpty()) return;
        if (session.phase() == LearningSession.Phase.TUTOR && session.canSendMessage()) {
            TutorChatRequest request = session.requestFor(text);
            session.addPlayerMessage(text);
            input.setText("");
            action.accept("Sfx:interact");
            askTutor(request);
        } else if (session.phase() == LearningSession.Phase.QUESTION) {
            submitTyped(text);
        }
    }

    private void readyForQuiz() {
        if (session.phase() == LearningSession.Phase.TUTOR) cancelPending();
        else if (session.phase() != LearningSession.Phase.RESULTS || isBusy()) return;
        long seed = session.startQuizLoading();
        var topic = session.topic();
        input.setText("");
        run(() -> service.buildQuiz(topic, seed), build -> session.quizReady(build.questions(), build.usedAi()));
    }

    private void choose(int option) {
        if (isBusy() || session.phase() != LearningSession.Phase.QUESTION
                || session.currentQuestion().type() != QuizQuestion.Type.MULTIPLE_CHOICE) return;
        session.answerChoice(option);
        afterAnswer();
    }

    private void submitTyped(String text) {
        QuizQuestion q = session.currentQuestion();
        if (q.type() != QuizQuestion.Type.TYPED) return;
        boolean exact = session.typedMatchesExactly(text);
        if (exact || !service.isAiReady() || session.knownMismatch(text) != null) {
            session.answerTyped(text, exact, null);
            afterAnswer();
            return;
        }
        String language = session.currentWord().dialect();
        run(() -> service.checkTyped(q, text, language), verdict -> {
            session.answerTyped(text, verdict.map(AiVerdict::isCorrect).orElse(false),
                    verdict.map(AiVerdict::feedback).orElse(null));
            afterAnswer();
        });
    }

    private void afterAnswer() {
        action.accept(session.lastCorrect() ? "Sfx:correct_answer" : "Sfx:incorrect_answer");
        input.setText("");
        refreshControls();
    }

    private void next() {
        if (session.phase() != LearningSession.Phase.FEEDBACK) return;
        session.next();
        if (session.phase() == LearningSession.Phase.RESULTS) {
            StudyTopics.recordResult(progress, session.topic().sceneId(), session.score());
        }
        refreshControls();
    }

    private void requestExit() {
        if ((session.phase() == LearningSession.Phase.QUESTION || session.phase() == LearningSession.Phase.FEEDBACK)
                && JOptionPane.showConfirmDialog(this, "Leave the quiz? Your progress in this quiz will not be saved.",
                "Advanced Learning", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        leave();
    }

    private void leave() {
        cancelPending();
        hits.clear();
        input.setVisible(false);
        session = null;
        action.accept("LearningExit");
    }

    private void refreshControls() {
        hits.clear();
        if (session == null) return;
        boolean chat = session.phase() == LearningSession.Phase.TUTOR;
        boolean typed = session.phase() == LearningSession.Phase.QUESTION
                && session.currentQuestion().type() == QuizQuestion.Type.TYPED;
        input.setVisible(chat || typed);
        input.setEnabled(!isBusy() && (typed || session.canSendMessage()));
        doLayout();
        if (isShowing()) {
            if (input.isVisible() && input.isEnabled()) input.requestFocusInWindow();
            else requestFocusInWindow();
        }
        repaint();
    }

    @Override public void doLayout() {
        input.setBounds(338 * getWidth() / 960, 438 * getHeight() / 576, 470 * getWidth() / 960, 44 * getHeight() / 576);
        input.setFont(BODY.deriveFont(Math.max(12f, 18f * getHeight() / 576f)));
    }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        hits.clear();
        if (session == null) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.scale(getWidth() / 960.0, getHeight() / 576.0);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            drawHeader(g);
            drawWords(g);
            panel(g, 338, 95, 602, 330, CREAM);
            switch (session.phase()) {
                case TUTOR -> drawTutor(g);
                case LOADING_QUIZ -> {
                    center(g, "Preparing your quiz…", BOLD.deriveFont(20f), 639, 250);
                    exitButton(g);
                }
                case QUESTION -> drawQuestion(g);
                case FEEDBACK -> drawFeedback(g);
                case RESULTS -> drawResults(g);
            }
            if (input.isVisible()) button(g, 818, 438, 122, 44, "Send", PINK, input.isEnabled(), this::send);
        } finally {
            g.dispose();
        }
    }

    private void drawHeader(Graphics2D g) {
        panel(g, 18, 12, 924, 65, PINK);
        g.setFont(TITLE);
        g.drawString(fit(g, "Advanced Learning — " + session.topic().title(), 716), 31, 38);
        String step = switch (session.phase()) {
            case TUTOR -> "Step 1 of 2: Practice with the AI Tutor";
            case LOADING_QUIZ -> "Step 2 of 2: Preparing your quiz…";
            case QUESTION, FEEDBACK -> "Step 2 of 2: Quiz  •  Question " + session.questionNumber() + " of " + session.quizSize();
            case RESULTS -> "Quiz complete";
        };
        g.setFont(BODY.deriveFont(14f));
        g.drawString(step, 31, 62);
        String mode = switch (session.phase()) {
            case TUTOR, LOADING_QUIZ -> service.isAiReady() ? "AI Tutor: on" : "Offline lesson";
            default -> session.quizUsedAi() ? "AI quiz" : "Offline quiz";
        };
        g.setFont(BOLD.deriveFont(13f));
        g.drawString(mode, 925 - g.getFontMetrics().stringWidth(mode), 38);
    }

    private void drawWords(Graphics2D g) {
        panel(g, 20, 95, 300, 416, CREAM);
        g.setFont(BOLD);
        g.drawString("Words in this lesson", 36, 122);
        int y = 150;
        for (LessonWord w : session.topic().words().subList(0, Math.min(5, session.topic().words().size()))) {
            g.setColor(INK);
            g.setFont(BOLD);
            List<String> words = StoryView.wrap(w.text(), g.getFontMetrics(), 268);
            int line = lines(g, words, 36, y, 16);
            g.setFont(BODY.deriveFont(14f));
            line = lines(g, StoryView.wrap(w.meaning(), g.getFontMetrics(), 268), 36, line + 2, 16);
            g.setColor(PLUM);
            g.setFont(BODY.deriveFont(12f));
            g.drawString(w.dialect(), 36, line + 2);
            y = Math.max(y + 66, line + 24);
        }
    }

    private void drawTutor(Graphics2D g) {
        // Lay out upward so the latest response remains visible after each turn.
        Graphics2D transcript = (Graphics2D) g.create();
        transcript.clipRect(350, 108, 577, 296);
        int y = 400 + 21 * chatScrollLines;
        List<ChatMessage> messages = session.chat();
        for (int i = messages.size() - 1; i >= 0 && y >= 108; i--) {
            ChatMessage m = messages.get(i);
            String label = m.role() == ChatMessage.Role.PLAYER ? "You: " : "AI Tutor: ";
            transcript.setFont(BOLD);
            int indent = transcript.getFontMetrics().stringWidth(label);
            transcript.setFont(BODY);
            List<String> wrapped = StoryView.wrap(m.text(), transcript.getFontMetrics(), 568 - indent);
            int top = y - (wrapped.size() - 1) * 21;
            int firstBaseline = 108 + transcript.getFontMetrics().getAscent();
            transcript.setColor(m.role() == ChatMessage.Role.PLAYER ? PLUM : INK);
            if (top >= firstBaseline) {
                transcript.setFont(BOLD);
                transcript.drawString(label, 352, top);
            }
            transcript.setFont(BODY);
            int baseline = top;
            for (String line : wrapped) {
                if (baseline >= firstBaseline) transcript.drawString(line, 352 + indent, baseline);
                baseline += 21;
            }
            y = top - 29;
        }
        if (y > 108 && chatScrollLines > 0) {
            chatScrollLines = Math.max(0, chatScrollLines - (y - 108 + 20) / 21);
            repaint();
        }
        transcript.dispose();
        g.setFont(BODY.deriveFont(Font.ITALIC, 14f));
        if (isBusy()) g.drawString("AI Tutor is typing…", 352, 420);
        else if (!session.canSendMessage()) g.drawString("Great practice! You're ready for the quiz.", 352, 420);
        exitButton(g);
        button(g, 690, 531, 250, 32, "I'm ready for the quiz →", PINK, true, this::readyForQuiz);
    }

    private void drawQuestion(Graphics2D g) {
        QuizQuestion q = session.currentQuestion();
        g.setFont(BOLD.deriveFont(19f));
        lines(g, StoryView.wrap(q.prompt(), g.getFontMetrics(), 565), 356, 135, 22);
        if (q.type() == QuizQuestion.Type.MULTIPLE_CHOICE) {
            for (int i = 0; i < q.options().size(); i++) {
                int choice = i;
                button(g, 356, 205 + i * 62, 565, 52, (i + 1) + ". " + q.options().get(i),
                        CREAM, true, () -> choose(choice));
            }
        } else {
            g.setFont(BODY.deriveFont(14f));
            g.drawString(isBusy() ? "Checking your answer with the AI Tutor…" : "Type your answer, then press Enter or Send.",
                    356, 215);
        }
        exitButton(g);
    }

    private void drawFeedback(Graphics2D g) {
        boolean correct = session.lastCorrect();
        panel(g, 356, 112, 565, 40, correct ? new Color(0xDFF2E3) : new Color(0xF9DEDC));
        g.setColor(correct ? GREEN : RED);
        g.setFont(BOLD.deriveFont(18f));
        g.drawString(correct ? "✔ Correct!" : "✘ Not quite", 370, 138);
        g.setColor(INK);
        g.setFont(BOLD);
        int y = lines(g, StoryView.wrap("Correct answer: " + session.currentQuestion().correctAnswerText(),
                g.getFontMetrics(), 565), 356, 181, 20) + 7;
        g.setFont(BODY);
        List<String> why = StoryView.wrap(session.lastExplanation(), g.getFontMetrics(), 565);
        while (y + (why.size() - 1) * g.getFontMetrics().getHeight() > 412 && g.getFont().getSize() > 12) {
            g.setFont(g.getFont().deriveFont((float) g.getFont().getSize() - 1));
            why = StoryView.wrap(session.lastExplanation(), g.getFontMetrics(), 565);
        }
        lines(g, why, 356, y, g.getFontMetrics().getHeight());
        exitButton(g);
        button(g, 740, 531, 200, 32, session.questionNumber() == session.quizSize() ? "See results →" : "Next question →",
                PINK, true, this::next);
    }

    private void drawResults(Graphics2D g) {
        center(g, "You got " + session.score() + " / " + session.quizSize(), TITLE.deriveFont(28f), 639, 150);
        List<Boolean> results = session.results();
        for (int i = 0; i < session.quizSize(); i++) {
            boolean correct = results.get(i);
            QuizQuestion q = session.questions().get(i);
            g.setColor(correct ? GREEN : RED);
            g.setFont(BODY);
            String cue = q.type() == QuizQuestion.Type.TYPED ? session.wordFor(q).meaning() : q.word();
            String summary = (correct ? "✔ " : "✘ ") + "Q" + (i + 1) + "   " + cue + "  →  " + q.correctAnswerText();
            g.drawString(fit(g, summary, 565), 356, 200 + i * 34);
        }
        g.setColor(INK);
        g.drawString("Best score: " + progress.getStoryValue("advanced.best." + session.topic().sceneId())
                + "/" + session.quizSize(), 356, 400);
        button(g, 520, 531, 200, 32, "Retry quiz", CREAM, true, this::readyForQuiz);
        button(g, 740, 531, 200, 32, "Back to the story", PINK, true, this::requestExit);
    }

    private void exitButton(Graphics2D g) { button(g, 20, 531, 140, 32, "Exit", CREAM, true, this::requestExit); }

    private void button(Graphics2D g, int x, int y, int w, int h, String label, Color fill, boolean enabled, Runnable click) {
        panel(g, x, y, w, h, enabled ? fill : YELLOW);
        g.setFont(BODY.deriveFont(15f));
        center(g, label, g.getFont(), x + w / 2, y + (h + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2);
        if (enabled) hits.add(new Hit(new Rectangle(x, y, w, h), () -> {
            action.accept("Sfx:selected_button");
            click.run();
        }));
    }

    private static int lines(Graphics2D g, List<String> lines, int x, int y, int height) {
        for (String line : lines) { g.drawString(line, x, y); y += height; }
        return y;
    }

    private static String fit(Graphics2D g, String text, int width) {
        if (g.getFontMetrics().stringWidth(text) <= width) return text;
        int end = text.length();
        while (end > 0 && g.getFontMetrics().stringWidth(text.substring(0, end) + "…") > width) end--;
        return text.substring(0, end) + "…";
    }

    private static void center(Graphics2D g, String text, Font font, int x, int y) {
        g.setFont(font);
        g.drawString(text, x - g.getFontMetrics().stringWidth(text) / 2, y);
    }

    private static void panel(Graphics2D g, int x, int y, int w, int h, Color fill) {
        g.setColor(INK);
        g.fillRoundRect(x + 3, y + 4, w, h, 17, 17);
        g.setColor(fill);
        g.fillRoundRect(x, y, w, h, 17, 17);
        g.setColor(INK);
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(x, y, w, h, 17, 17);
    }
}
