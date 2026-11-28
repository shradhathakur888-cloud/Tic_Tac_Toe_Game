package crosswire;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** The match window: scoreboard, board, status line, rematch and leave buttons. */
final class GameFrame extends JFrame {
    private final GameSession gs;
    private final Runnable backToLobby;
    private final BoardPanel boardPanel;
    private final JLabel status = new JLabel("", SwingConstants.CENTER);
    private final JLabel roundLabel = new JLabel("", SwingConstants.CENTER);
    private final PillButton rematch = new PillButton("Rematch", Theme.ACCENT, false);
    private final PillButton leave = new PillButton("Leave game", Theme.MUTED, true);
    private final ScoreCard youCard, oppCard, drawCard;
    private boolean disconnectShown = false;

    GameFrame(GameSession gs, Runnable backToLobby) {
        super("CrossWire Duel  -  " + gs.myName + " vs " + gs.oppName);
        this.gs = gs;
        this.backToLobby = backToLobby;
        setIconImages(Logo.icons());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(18, 22, 18, 22));

        // header
        JPanel header = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        header.setOpaque(false);
        header.add(new JLabel(new ImageIcon(Logo.image(40))));
        JLabel title = new JLabel("CrossWire Duel");
        title.setFont(Theme.font(Font.BOLD, 22));
        title.setForeground(Theme.TEXT);
        header.add(title);

        // scoreboard
        youCard = new ScoreCard(gs.myName + " (you)", gs.me, Theme.mark(gs.me));
        oppCard = new ScoreCard(gs.oppName, gs.them, Theme.mark(gs.them));
        drawCard = new ScoreCard("Draws", ' ', Theme.MUTED);
        JPanel scores = new JPanel(new GridLayout(1, 3, 10, 0));
        scores.setOpaque(false);
        scores.add(youCard);
        scores.add(drawCard);
        scores.add(oppCard);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(scores, BorderLayout.CENTER);

        // status + board
        status.setFont(Theme.font(Font.BOLD, 18));
        roundLabel.setFont(Theme.font(Font.PLAIN, 12));
        roundLabel.setForeground(Theme.MUTED);
        JPanel statusBox = new JPanel(new GridLayout(2, 1));
        statusBox.setOpaque(false);
        statusBox.add(status);
        statusBox.add(roundLabel);

        boardPanel = new BoardPanel(gs);
        JPanel mid = new JPanel(new BorderLayout(0, 8));
        mid.setOpaque(false);
        mid.add(statusBox, BorderLayout.NORTH);
        mid.add(boardPanel, BorderLayout.CENTER);

        // buttons
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        buttons.setOpaque(false);
        buttons.add(rematch);
        buttons.add(leave);

        root.add(top, BorderLayout.NORTH);
        root.add(mid, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);

        rematch.addActionListener(e -> gs.requestRematch());
        leave.addActionListener(e -> exitGame());
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exitGame(); }
        });

        gs.setChangeListener(this::refresh);
        refresh();

        setMinimumSize(new Dimension(470, 650));
        setSize(500, 700);
        setLocationRelativeTo(null);
        setVisible(true);
    }

    private void exitGame() {
        if (gs.connected && gs.state == GameSession.State.PLAYING) {
            int r = JOptionPane.showConfirmDialog(this,
                    "A round is in progress. Leave the game anyway?",
                    "Leave game", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (r != JOptionPane.YES_OPTION) return;
        }
        gs.leave();
        dispose();
        backToLobby.run();
    }

    private void refresh() {
        boardPanel.sync();

        youCard.set(gs.myScore, gs.connected && gs.state == GameSession.State.PLAYING && gs.turn == gs.me);
        oppCard.set(gs.oppScore, gs.connected && gs.state == GameSession.State.PLAYING && gs.turn == gs.them);
        drawCard.set(gs.draws, false);
        roundLabel.setText("Round " + (gs.round + 1) + (gs.host ? "   -   you are hosting" : "   -   you joined"));

        if (!gs.connected) {
            setStatus(gs.disconnectReason, Theme.DANGER);
            rematch.setText("Rematch");
            rematch.setEnabled(false);
            if (!disconnectShown) {
                disconnectShown = true;
                SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(this,
                        gs.disconnectReason + "\nThe match has ended. Use \"Leave game\" to return to the lobby.",
                        "Disconnected", JOptionPane.WARNING_MESSAGE));
            }
            return;
        }

        switch (gs.state) {
            case PLAYING:
                if (gs.turn == gs.me) setStatus("Your turn - place your " + gs.me, Theme.mark(gs.me));
                else setStatus("Waiting for " + gs.oppName + "...", Theme.MUTED);
                rematch.setText("Rematch");
                rematch.setEnabled(false);
                break;
            case WON:
                if (gs.winner == gs.me) setStatus("You won this round!", Theme.ACCENT);
                else setStatus(gs.oppName + " won this round", Theme.mark(gs.them));
                updateRematchButton();
                break;
            case DRAW:
                setStatus("It's a draw", Theme.TEXT);
                updateRematchButton();
                break;
        }
    }

    private void updateRematchButton() {
        if (gs.iWantRematch) {
            rematch.setText("Waiting for " + gs.oppName + "...");
            rematch.setEnabled(false);
        } else {
            rematch.setText(gs.oppWantsRematch ? "Accept rematch" : "Rematch");
            rematch.setEnabled(true);
        }
    }

    private void setStatus(String text, Color c) {
        status.setText(text);
        status.setForeground(c);
    }

    /** Small rounded card showing a name and a score; glows when it is that player's turn. */
    private static final class ScoreCard extends RoundPanel {
        private final JLabel score = new JLabel("0", SwingConstants.CENTER);
        private final Color accent;

        ScoreCard(String name, char mark, Color accent) {
            super(Theme.PANEL, 22);
            this.accent = accent;
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(8, 8, 10, 8));
            JLabel n = new JLabel(mark == ' ' ? name : name + "  " + mark, SwingConstants.CENTER);
            n.setFont(Theme.font(Font.PLAIN, 12));
            n.setForeground(accent);
            score.setFont(Theme.font(Font.BOLD, 30));
            score.setForeground(Theme.TEXT);
            add(n, BorderLayout.NORTH);
            add(score, BorderLayout.CENTER);
        }

        void set(int value, boolean active) {
            score.setText(String.valueOf(value));
            setBorderColor(active ? accent : null);
        }
    }
}
