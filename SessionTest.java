package crosswire;

import javax.swing.SwingUtilities;
import java.net.*;

public class SessionTest {
    static void edt() throws Exception { SwingUtilities.invokeAndWait(() -> {}); Thread.sleep(150); SwingUtilities.invokeAndWait(() -> {}); }
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) System.exit(1); }

    public static void main(String[] a) throws Exception {
        System.setProperty("java.awt.headless", "true");
        ServerSocket ss = new ServerSocket(0);
        int port = ss.getLocalPort();
        Socket cs = new Socket("127.0.0.1", port);
        Socket hs = ss.accept();
        Connection hc = new Connection(hs), gc = new Connection(cs);
        gc.send(Connection.hello("Guesty")); hc.send(Connection.hello("Hosty"));
        check("Guesty".equals(Connection.parseHello(hc.readLine())), "handshake host sees guest name");
        check("Hosty".equals(Connection.parseHello(gc.readLine())), "handshake guest sees host name");
        check(Connection.parseHello("GET / HTTP/1.1") == null, "random client rejected");

        GameSession h = new GameSession(true, "Hosty", "Guesty", hc);
        GameSession g = new GameSession(false, "Guesty", "Hosty", gc);
        hc.start(h); gc.start(g);

        // round 1: X (host) starts. X wins on top row: 0,1,2 ; O plays 3,4
        SwingUtilities.invokeAndWait(() -> g.playLocal(0)); edt();
        check(g.board.get(0) == ' ' && h.board.get(0) == ' ', "guest cannot move on host's turn");
        SwingUtilities.invokeAndWait(() -> h.playLocal(0)); edt();
        check(g.board.get(0) == 'X', "host move reaches guest");
        SwingUtilities.invokeAndWait(() -> h.playLocal(1)); edt();
        check(h.board.get(1) == ' ', "host cannot play twice");
        SwingUtilities.invokeAndWait(() -> g.playLocal(0)); edt();
        check(g.board.get(0) == 'X' && !g.pending, "occupied cell ignored");
        SwingUtilities.invokeAndWait(() -> g.playLocal(3)); edt();
        check(h.board.get(3) == 'O' && g.board.get(3) == 'O', "guest move validated and echoed");
        SwingUtilities.invokeAndWait(() -> h.playLocal(1)); edt();
        SwingUtilities.invokeAndWait(() -> g.playLocal(4)); edt();
        SwingUtilities.invokeAndWait(() -> h.playLocal(2)); edt();
        check(h.state == GameSession.State.WON && g.state == GameSession.State.WON, "winner detected on both");
        check(h.myScore == 1 && g.oppScore == 1 && g.myScore == 0, "scores updated");

        SwingUtilities.invokeAndWait(h::requestRematch); edt();
        check(h.state == GameSession.State.WON, "rematch waits for both");
        SwingUtilities.invokeAndWait(g::requestRematch); edt();
        check(h.state == GameSession.State.PLAYING && g.state == GameSession.State.PLAYING, "rematch starts new round");
        check(h.turn == 'O' && g.turn == 'O', "starter alternates (O starts round 2)");
        check(h.board.get(0) == ' ' && g.board.get(0) == ' ', "board cleared");

        // draw: O starts. sequence O X O X X O X O X  -> classic draw
        int[] seq = {0, 1, 2, 4, 3, 5, 7, 6, 8};
        // verify no one wins with these: O:0,2,3,6? compute by playing
        for (int i = 0; i < seq.length; i++) {
            final int cell = seq[i];
            boolean oTurn = (i % 2 == 0);
            SwingUtilities.invokeAndWait(() -> { if (oTurn) g.playLocal(cell); else h.playLocal(cell); }); edt();
        }
        System.out.println("state after sequence: " + h.state + " / " + g.state);

        // disconnect
        SwingUtilities.invokeAndWait(g::leave); edt(); Thread.sleep(300); edt();
        check(!h.connected && !h.disconnectReason.isEmpty(), "host notices guest leaving: " + h.disconnectReason);
        System.out.println("ALL OK");
        System.exit(0);
    }
}
