package crosswire;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.net.*;
import java.util.List;

/** Start screen: choose a name, then create a game (host) or join one by IP address. */
final class LobbyFrame extends JFrame {
    private static final String DEFAULT_PORT = "5050";

    private final CardLayout cards = new CardLayout();
    private final JPanel stack = new JPanel(cards);
    private final JTextField nameField = field(Settings.get("name", ""));
    private final JTextField hostPort = field(Settings.get("hostPort", DEFAULT_PORT));
    private final JTextField joinHost = field(Settings.get("joinHost", ""));
    private final JTextField joinPort = field(Settings.get("joinPort", DEFAULT_PORT));
    private final JLabel error = new JLabel(" ");
    private final JLabel waitingInfo = new JLabel();
    private final PillButton createBtn = new PillButton("Create game", Theme.ACCENT, false);
    private final PillButton joinBtn = new PillButton("Join game", Theme.O_COL, false);
    private volatile ServerSocket serverSocket;
    private volatile boolean cancelled;

    LobbyFrame() {
        super("CrossWire Duel");
        setIconImages(Logo.icons());
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setContentPane(buildContent());
        setSize(820, 520);
        setResizable(false);
        setLocationRelativeTo(null);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { stopHosting(); }
        });
    }

    // ---- layout ----------------------------------------------------------------------------

    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(brandPanel(), BorderLayout.WEST);

        stack.setOpaque(false);
        stack.add(menuPanel(), "menu");
        stack.add(waitingPanel(), "wait");
        root.add(stack, BorderLayout.CENTER);
        return root;
    }

    private JComponent brandPanel() {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.aa(g);
                g.setPaint(new GradientPaint(0, 0, new Color(0x12203A), 0, getHeight(), new Color(0x0A3B45)));
                g.fillRect(0, 0, getWidth(), getHeight());
                Graphics2D lg = (Graphics2D) g.create();
                lg.translate(getWidth() / 2 - 80, 90);
                Logo.paint(lg, 160);
                lg.dispose();
                g.setColor(Theme.TEXT);
                g.setFont(Theme.font(Font.BOLD, 34));
                center(g, "CrossWire", 305);
                g.setColor(Theme.ACCENT);
                g.setFont(Theme.font(Font.BOLD, 15));
                center(g, "D  U  E  L", 332);
                g.setColor(Theme.MUTED);
                g.setFont(Theme.font(Font.PLAIN, 14));
                center(g, "Two machines. One grid.", 380);
                g.dispose();
            }

            private void center(Graphics2D g, String s, int y) {
                g.drawString(s, (getWidth() - g.getFontMetrics().stringWidth(s)) / 2, y);
            }
        };
        p.setPreferredSize(new Dimension(320, 0));
        return p;
    }

    private JComponent menuPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(26, 32, 20, 32));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL; c.gridwidth = 2;

        p.add(label("Your player name", 13, Theme.MUTED), c);
        c.gridy++; c.insets = new Insets(4, 0, 18, 0);
        p.add(nameField, c);

        // host section
        c.gridy++; c.insets = new Insets(0, 0, 0, 0);
        RoundPanel host = new RoundPanel(Theme.PANEL, 22);
        host.setLayout(new GridBagLayout());
        host.setBorder(new EmptyBorder(14, 16, 14, 16));
        GridBagConstraints h = new GridBagConstraints();
        h.gridx = 0; h.gridy = 0; h.gridwidth = 2; h.anchor = GridBagConstraints.WEST;
        host.add(label("Host a game  (you play X)", 15, Theme.TEXT), h);
        h.gridy++; h.gridwidth = 1; h.insets = new Insets(10, 0, 0, 10);
        host.add(label("Port", 13, Theme.MUTED), h);
        h.gridx = 1; h.weightx = 1; h.fill = GridBagConstraints.HORIZONTAL;
        host.add(hostPort, h);
        h.gridx = 0; h.gridy++; h.gridwidth = 2; h.fill = GridBagConstraints.NONE; h.weightx = 0;
        h.anchor = GridBagConstraints.EAST;
        host.add(createBtn, h);
        p.add(host, c);

        // join section
        c.gridy++; c.insets = new Insets(14, 0, 0, 0);
        RoundPanel join = new RoundPanel(Theme.PANEL, 22);
        join.setLayout(new GridBagLayout());
        join.setBorder(new EmptyBorder(14, 16, 14, 16));
        GridBagConstraints j = new GridBagConstraints();
        j.gridx = 0; j.gridy = 0; j.gridwidth = 4; j.anchor = GridBagConstraints.WEST;
        join.add(label("Join a game  (you play O)", 15, Theme.TEXT), j);
        j.gridy++; j.gridwidth = 1; j.insets = new Insets(10, 0, 0, 10); j.fill = GridBagConstraints.NONE;
        join.add(label("Host IP", 13, Theme.MUTED), j);
        j.gridx = 1; j.weightx = 1; j.fill = GridBagConstraints.HORIZONTAL;
        join.add(joinHost, j);
        j.gridx = 2; j.weightx = 0; j.fill = GridBagConstraints.NONE;
        join.add(label("Port", 13, Theme.MUTED), j);
        j.gridx = 3; j.fill = GridBagConstraints.HORIZONTAL; j.insets = new Insets(10, 0, 0, 0);
        joinPort.setColumns(5);
        join.add(joinPort, j);
        j.gridx = 0; j.gridy++; j.gridwidth = 4; j.fill = GridBagConstraints.NONE; j.weightx = 0;
        j.anchor = GridBagConstraints.EAST; j.insets = new Insets(10, 0, 0, 0);
        join.add(joinBtn, j);
        p.add(join, c);

        c.gridy++; c.insets = new Insets(14, 0, 0, 0);
        error.setFont(Theme.font(Font.PLAIN, 13));
        error.setForeground(Theme.DANGER);
        p.add(error, c);

        c.gridy++; c.weighty = 1;
        p.add(Box.createVerticalGlue(), c);

        createBtn.addActionListener(e -> startHosting());
        joinBtn.addActionListener(e -> joinGame());
        return p;
    }

    private JComponent waitingPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.gridy = 0; c.insets = new Insets(6, 0, 6, 0);

        JLabel title = label("Waiting for an opponent...", 24, Theme.TEXT);
        p.add(title, c);
        c.gridy++;
        p.add(label("Ask them to choose \"Join game\" and enter this address:", 13, Theme.MUTED), c);
        c.gridy++; c.insets = new Insets(14, 0, 14, 0);
        waitingInfo.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        waitingInfo.setForeground(Theme.ACCENT);
        waitingInfo.setHorizontalAlignment(SwingConstants.CENTER);
        RoundPanel box = new RoundPanel(Theme.PANEL, 22);
        box.setBorder(new EmptyBorder(16, 26, 16, 26));
        box.add(waitingInfo);
        p.add(box, c);
        c.gridy++; c.insets = new Insets(6, 0, 6, 0); c.fill = GridBagConstraints.HORIZONTAL;
        JProgressBar bar = new JProgressBar();
        bar.setIndeterminate(true);
        bar.setBorderPainted(false);
        bar.setBackground(Theme.PANEL);
        bar.setForeground(Theme.O_COL);
        bar.setPreferredSize(new Dimension(260, 6));
        p.add(bar, c);
        c.gridy++; c.fill = GridBagConstraints.NONE; c.insets = new Insets(18, 0, 0, 0);
        PillButton cancel = new PillButton("Cancel", Theme.MUTED, true);
        cancel.addActionListener(e -> { stopHosting(); cards.show(stack, "menu"); });
        p.add(cancel, c);
        return p;
    }

    private static JLabel label(String t, int size, Color col) {
        JLabel l = new JLabel(t);
        l.setFont(Theme.font(size >= 15 ? Font.BOLD : Font.PLAIN, size));
        l.setForeground(col);
        return l;
    }

    private static JTextField field(String text) {
        JTextField f = new JTextField(text);
        f.setFont(Theme.font(Font.PLAIN, 15));
        f.setBackground(Theme.PANEL2);
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.ACCENT);
        f.setBorder(new CompoundBorder(new LineBorder(Theme.GRID, 1, true), new EmptyBorder(7, 10, 7, 10)));
        return f;
    }

    // ---- validation helpers ------------------------------------------------------------------

    private void showError(String msg) { error.setText(msg == null || msg.isEmpty() ? " " : msg); }

    private String requireName() {
        String n = Settings.cleanName(nameField.getText());
        if (n == null) {
            showError("Please enter a player name first.");
            nameField.requestFocus();
        }
        return n;
    }

    private Integer parsePort(String text) {
        try {
            int p = Integer.parseInt(text.trim());
            if (p >= 1024 && p <= 65535) return p;
        } catch (NumberFormatException ignored) { }
        showError("Port must be a number between 1024 and 65535.");
        return null;
    }

    private void setBusy(boolean busy) {
        createBtn.setEnabled(!busy);
        joinBtn.setEnabled(!busy);
    }

    // ---- hosting ---------------------------------------------------------------------------

    private void startHosting() {
        showError("");
        String name = requireName();
        if (name == null) return;
        Integer port = parsePort(hostPort.getText());
        if (port == null) return;

        ServerSocket ss;
        try {
            ss = new ServerSocket(port);
        } catch (IOException ex) {
            showError("Port " + port + " is not available. Is another game already using it?");
            return;
        }
        Settings.put("name", name);
        Settings.put("hostPort", String.valueOf(port));
        Settings.save();

        serverSocket = ss;
        cancelled = false;
        List<String> ips = Connection.localAddresses();
        String ip = ips.isEmpty() ? "(no network found)" : ips.get(0);
        waitingInfo.setText(ip + " : " + port);
        waitingInfo.setToolTipText(ips.size() > 1 ? "Other addresses: " + ips : null);
        cards.show(stack, "wait");

        Thread t = new Thread(() -> acceptLoop(ss, name), "cw-accept");
        t.setDaemon(true);
        t.start();
    }

    private void acceptLoop(ServerSocket ss, String name) {
        try {
            while (!cancelled) {
                Socket s = ss.accept();
                try {
                    Connection conn = new Connection(s);
                    String opp = Connection.parseHello(conn.readLine());
                    if (opp == null) { conn.close(); continue; }   // not a CrossWire client
                    conn.send(Connection.hello(name));
                    ss.close();
                    final String oppName = opp;
                    SwingUtilities.invokeLater(() -> openGame(true, name, oppName, conn));
                    return;
                } catch (IOException ex) {
                    try { s.close(); } catch (IOException ignored) { }
                }
            }
        } catch (IOException ex) {
            if (!cancelled) {
                SwingUtilities.invokeLater(() -> {
                    showError("Hosting stopped: " + ex.getMessage());
                    cards.show(stack, "menu");
                });
            }
        }
    }

    private void stopHosting() {
        cancelled = true;
        ServerSocket ss = serverSocket;
        if (ss != null) {
            try { ss.close(); } catch (IOException ignored) { }
        }
    }

    // ---- joining ---------------------------------------------------------------------------

    private void joinGame() {
        showError("");
        String name = requireName();
        if (name == null) return;
        String host = joinHost.getText().trim();
        if (host.isEmpty()) {
            showError("Enter the host's IP address (shown on the host's screen).");
            joinHost.requestFocus();
            return;
        }
        Integer port = parsePort(joinPort.getText());
        if (port == null) return;

        Settings.put("name", name);
        Settings.put("joinHost", host);
        Settings.put("joinPort", String.valueOf(port));
        Settings.save();

        setBusy(true);
        showError("Connecting...");
        Thread t = new Thread(() -> {
            try {
                Socket s = new Socket();
                s.connect(new InetSocketAddress(host, port), 5000);
                Connection conn = new Connection(s);
                conn.send(Connection.hello(name));
                String opp = Connection.parseHello(conn.readLine());
                if (opp == null) {
                    conn.close();
                    fail("That address is not running a CrossWire game.");
                    return;
                }
                SwingUtilities.invokeLater(() -> openGame(false, name, opp, conn));
            } catch (UnknownHostException e) {
                fail("Unknown host \"" + host + "\". Check the IP address.");
            } catch (SocketTimeoutException e) {
                fail("Timed out. Check the IP, the port and that both PCs are on the same network.");
            } catch (ConnectException e) {
                fail("Nobody is hosting at " + host + ":" + port + ". Ask the host to create the game first.");
            } catch (IOException e) {
                fail("Could not connect: " + e.getMessage());
            }
        }, "cw-join");
        t.setDaemon(true);
        t.start();
    }

    private void fail(String msg) {
        SwingUtilities.invokeLater(() -> { showError(msg); setBusy(false); });
    }

    // ---- hand-over to the game window ------------------------------------------------------

    private void openGame(boolean host, String myName, String oppName, Connection conn) {
        GameSession session = new GameSession(host, myName, oppName, conn);
        new GameFrame(session, Main::showLobby);   // must exist before messages start flowing
        conn.start(session);
        dispose();
    }
}
