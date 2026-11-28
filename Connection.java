package crosswire;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * One TCP link to the opponent. Messages are single text lines.
 * A reader thread delivers them to a Listener; a heartbeat (PING) lets us notice
 * a dead network or a crashed opponent within a few seconds (disconnect handling).
 */
final class Connection {
    interface Listener {
        void onMessage(String line);
        void onClosed(String reason);
    }

    static final String MAGIC = "CROSSWIRE/1";
    private static final int HANDSHAKE_TIMEOUT_MS = 5000;
    private static final int IDLE_TIMEOUT_MS = 15000;
    private static final int PING_EVERY_SECONDS = 4;

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private volatile Listener listener;
    private ScheduledExecutorService pinger;

    Connection(Socket socket) throws IOException {
        this.socket = socket;
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(HANDSHAKE_TIMEOUT_MS);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new BufferedWriter(
                new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)), false);
    }

    // ---- handshake -------------------------------------------------------------------------

    static String hello(String name) { return MAGIC + " " + name; }

    /** @return the opponent's name, or null if the line is not a valid CrossWire greeting. */
    static String parseHello(String line) {
        if (line == null || !line.startsWith(MAGIC + " ")) return null;
        return Settings.cleanName(line.substring(MAGIC.length() + 1));
    }

    String readLine() throws IOException { return in.readLine(); }

    // ---- live session ----------------------------------------------------------------------

    void start(Listener l) {
        this.listener = l;
        try {
            socket.setSoTimeout(IDLE_TIMEOUT_MS);
        } catch (SocketException e) {
            fail("Connection lost");
            return;
        }
        Thread reader = new Thread(this::readLoop, "cw-reader");
        reader.setDaemon(true);
        reader.start();

        pinger = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "cw-ping");
            t.setDaemon(true);
            return t;
        });
        pinger.scheduleAtFixedRate(() -> send("PING"), PING_EVERY_SECONDS, PING_EVERY_SECONDS, TimeUnit.SECONDS);
    }

    private void readLoop() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.equals("PING")) continue;
                if (line.equals("BYE")) { fail("Your opponent left the game."); return; }
                Listener l = listener;
                if (l != null) l.onMessage(line);
            }
            fail("Your opponent closed the connection.");
        } catch (SocketTimeoutException e) {
            fail("Your opponent stopped responding.");
        } catch (IOException e) {
            fail("The connection was lost.");
        }
    }

    synchronized void send(String line) {
        if (closed.get()) return;
        out.print(line);
        out.print('\n');
        out.flush();
        if (out.checkError()) fail("The connection was lost.");
    }

    /** Closes because of a network problem and tells the listener. */
    private void fail(String reason) {
        if (shutdown()) {
            Listener l = listener;
            if (l != null) l.onClosed(reason);
        }
    }

    /** Closes silently (we chose to leave). */
    void close() { shutdown(); }

    private boolean shutdown() {
        if (!closed.compareAndSet(false, true)) return false;
        if (pinger != null) pinger.shutdownNow();
        try { socket.close(); } catch (IOException ignored) { }
        return true;
    }

    // ---- helpers ---------------------------------------------------------------------------

    /** Non-loopback IPv4 addresses of this PC, so the host can tell the opponent where to connect. */
    static List<String> localAddresses() {
        List<String> result = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) continue;
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && !a.isLinkLocalAddress()) result.add(a.getHostAddress());
                }
            }
        } catch (SocketException ignored) { }
        return result;
    }
}
