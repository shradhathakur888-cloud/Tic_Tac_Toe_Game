package crosswire;

import javax.swing.SwingUtilities;

/**
 * Game logic for one networked match. The HOST is authoritative: the guest only asks (TRY),
 * the host validates and announces the accepted move (MOVE) to both sides.
 * All state changes happen on the Swing thread, so no extra locking is needed.
 *
 * Protocol (one text line each):
 *   TRY n     guest -> host   "I'd like to play cell n"
 *   MOVE n    host  -> guest  "cell n was played by whoever's turn it was"
 *   REJECT    host  -> guest  "that move was not allowed"
 *   REMATCH   either way      "I want another round"
 *   PING/BYE  handled by Connection
 */
final class GameSession implements Connection.Listener {
    enum State { PLAYING, WON, DRAW }

    final boolean host;
    final char me, them;
    final String myName, oppName;
    final Board board = new Board();

    private final Connection conn;
    private Runnable changed = () -> { };

    int round = 0, myScore = 0, oppScore = 0, draws = 0;
    char turn = 'X', winner = ' ';
    int[] winLine = null;
    State state = State.PLAYING;
    boolean connected = true, iWantRematch = false, oppWantsRematch = false, pending = false;
    String disconnectReason = "";

    GameSession(boolean host, String myName, String oppName, Connection conn) {
        this.host = host;
        this.me = host ? 'X' : 'O';
        this.them = host ? 'O' : 'X';
        this.myName = myName;
        this.oppName = oppName;
        this.conn = conn;
        startRound();
    }

    void setChangeListener(Runnable r) { this.changed = r; }

    boolean myTurn() { return connected && state == State.PLAYING && turn == me; }

    private void startRound() {
        board.reset();
        winLine = null;
        winner = ' ';
        state = State.PLAYING;
        turn = (round % 2 == 0) ? 'X' : 'O';   // the starting player alternates every round
        iWantRematch = oppWantsRematch = pending = false;
    }

    // ---- local actions ---------------------------------------------------------------------

    void playLocal(int idx) {
        if (!myTurn() || pending || !board.isFree(idx)) return;
        if (host) {
            applyMove(idx);
            conn.send("MOVE " + idx);
        } else {
            pending = true;
            conn.send("TRY " + idx);
        }
    }

    void requestRematch() {
        if (!connected || state == State.PLAYING || iWantRematch) return;
        iWantRematch = true;
        conn.send("REMATCH");
        maybeStartRematch();
        changed.run();
    }

    void leave() {
        connected = false;
        conn.send("BYE");
        conn.close();
    }

    // ---- network input (delivered on the reader thread, handled on the Swing thread) ---------

    @Override public void onMessage(String line) { SwingUtilities.invokeLater(() -> handle(line)); }

    @Override public void onClosed(String reason) {
        SwingUtilities.invokeLater(() -> {
            if (!connected) return;
            connected = false;
            disconnectReason = reason;
            changed.run();
        });
    }

    private void handle(String line) {
        if (!connected) return;
        String[] p = line.split(" ");
        switch (p[0]) {
            case "TRY":
                if (host) {
                    int idx = parseCell(p);
                    if (state == State.PLAYING && turn == them && board.isFree(idx)) {
                        applyMove(idx);
                        conn.send("MOVE " + idx);
                    } else {
                        conn.send("REJECT");
                    }
                }
                break;
            case "MOVE":
                if (!host) {
                    int idx = parseCell(p);
                    if (state == State.PLAYING && board.isFree(idx)) applyMove(idx);
                }
                break;
            case "REJECT":
                pending = false;
                changed.run();
                break;
            case "REMATCH":
                if (state != State.PLAYING) {
                    oppWantsRematch = true;
                    maybeStartRematch();
                    changed.run();
                }
                break;
            default:
                break; // unknown message: ignore (forward compatibility)
        }
    }

    private static int parseCell(String[] p) {
        try {
            return p.length > 1 ? Integer.parseInt(p[1]) : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    // ---- rules -----------------------------------------------------------------------------

    private void applyMove(int idx) {
        board.place(idx, turn);
        pending = false;
        winLine = board.winningLine();
        if (winLine != null) {
            winner = turn;
            state = State.WON;
            if (winner == me) myScore++; else oppScore++;
        } else if (board.isFull()) {
            state = State.DRAW;
            draws++;
        } else {
            turn = (turn == 'X') ? 'O' : 'X';
        }
        changed.run();
    }

    private void maybeStartRematch() {
        if (iWantRematch && oppWantsRematch && state != State.PLAYING) {
            round++;
            startRound();
        }
    }
}
