import java.awt.BorderLayout;
import java.awt.AlphaComposite;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.lang.management.ManagementFactory;
import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.concurrent.TimeUnit;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.Stack;
import com.sun.management.ThreadMXBean;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineUnavailableException;
import javax.swing.BorderFactory;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.KeyStroke;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.UIManager;

public class Main extends JFrame {
    private static final String UI_FONT = "Lucida Console";
    private static final Color GAME_BACKGROUND = new Color(12, 11, 12);
    private static final Color PANEL_COLOR = new Color(38, 27, 21);
    private static final Color TEXT_COLOR = new Color(255, 239, 199);
    private static final Color MUTED_TEXT = new Color(194, 164, 125);
    private static final Color BRICK_COLOR = new Color(157, 98, 57);
    private static final String INTRO_SCREEN = "intro";
    private static final String MENU_SCREEN = "menu";
    private static final String GAME_SCREEN = "game";
    private static final int SEARCH_TIMING_WARMUP_RUNS = 1;
    private static final int SEARCH_TIMING_SAMPLE_RUNS = 5;
    private static final String[] ALGORITHMS = {
        "BFS", "DFS", "BIDIRECTIONAL BFS", "GREEDY BEST-FIRST", "DIJKSTRA", "A*"
    };

    static {
        UIManager.put("swing.aatext", Boolean.FALSE);
        UIManager.put("Button.font", new Font(UI_FONT, Font.BOLD, 16));
        UIManager.put("ComboBox.font", new Font(UI_FONT, Font.BOLD, 17));
        UIManager.put("Label.font", new Font(UI_FONT, Font.PLAIN, 16));
        UIManager.put("OptionPane.messageFont", new Font(UI_FONT, Font.BOLD, 18));
        UIManager.put("OptionPane.buttonFont", new Font(UI_FONT, Font.BOLD, 16));
    }

    private final JComboBox<Integer> sizeCombo = new JComboBox<Integer>(
            new Integer[] {5, 10, 20, 30, 50});
    private final MazePanel mazePanel = new MazePanel();
    private final JLabel timeLabel = new JLabel("Execution Time: --");
    private final JLabel visitedLabel = new JLabel("Visited Cells: --");
    private final JLabel memoryLabel = new JLabel("Memory Allocated: --");
    private final JLabel pathLabel = new JLabel("Path Length: --");
    private final JLabel pathCostLabel = new JLabel("Path Cost: --");
    private final JLabel statusLabel = new JLabel("Generate a maze or select a size.");
    private final JButton generateButton = new JButton("Generate Maze");
    private final JButton bfsButton = new JButton("Solve with BFS");
    private final JButton dfsButton = new JButton("Solve with DFS");
    private final JButton bidirectionalButton = new JButton("Bidirectional BFS");
    private final JButton greedyButton = new JButton("Greedy Best-First");
    private final JButton dijkstraButton = new JButton("Solve with Dijkstra");
    private final JButton aStarButton = new JButton("Solve with A*");
    private final JButton musicButton = new JButton("Music: On");
    private final JComboBox<Integer> menuSizeCombo = new JComboBox<Integer>(
            new Integer[] {5, 10, 20, 30, 50});
    private final JButton menuMusicButton = new JButton("Music: On");
    private final CardLayout screenLayout = new CardLayout();
    private final JPanel screens = new JPanel(screenLayout);

    private char[][] maze;
    private int[][] terrainCosts;
    private Timer animationTimer;
    private Timer pathWalkTimer;
    private boolean mazeCompleted;
    private String completionMethod = "MANUAL";
    private SwingWorker<RunResult, Void> activeWorker;
    private final Map<String, RunResult> runResults = new HashMap<String, RunResult>();
    private volatile Process musicProcess;
    private volatile File musicStopSignal;
    private volatile File musicPauseSignal;
    private volatile File musicDuckSignal;
    private volatile Process completionSoundProcess;
    private volatile File completionSoundStopSignal;
    private Clip movementSound;
    private Clip buttonSound;
    private Clip bfsSound;
    private Clip dfsSound;
    private Clip bfsSearchSound;
    private Clip dfsSearchSound;
    private Clip bidirectionalSearchSound;
    private Clip greedySearchSound;
    private Clip dijkstraSearchSound;
    private Clip aStarSearchSound;
    private Clip activeSearchSound;
    private File activeSearchDuckSignal;

    /** Creates the main window, builds its controls, and displays an initial maze. */
    public Main() {
        super("Pixel Maze - Maze Escape");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1360, 820);
        setMinimumSize(new Dimension(1320, 740));
        setLocationRelativeTo(null);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            stopMusic();
            stopCompletionSound();
            stopAlgorithmLoop();
            closeSound(movementSound);
            closeSound(buttonSound);
            closeSound(bfsSound);
            closeSound(dfsSound);
            closeSound(bfsSearchSound);
            closeSound(dfsSearchSound);
            closeSound(bidirectionalSearchSound);
            closeSound(greedySearchSound);
            closeSound(dijkstraSearchSound);
            closeSound(aStarSearchSound);
        }, "maze-audio-shutdown"));
        buildLayout();
        generateMaze((Integer) sizeCombo.getSelectedItem());
        initializeMovementSound();
        musicButton.addActionListener(event -> {
            playSound(buttonSound);
            toggleMusic();
        });
        addWindowListener(new WindowAdapter() {
            /** Releases audio processes and clips when the application window closes. */
            @Override
            public void windowClosing(WindowEvent event) {
                stopMusic();
                stopCompletionSound();
                stopAlgorithmLoop();
                closeSound(movementSound);
                closeSound(buttonSound);
                closeSound(bfsSound);
                closeSound(dfsSound);
                closeSound(bfsSearchSound);
                closeSound(dfsSearchSound);
                closeSound(bidirectionalSearchSound);
                closeSound(greedySearchSound);
                closeSound(dijkstraSearchSound);
                closeSound(aStarSearchSound);
            }
        });
        startMusic();
        Timer introTimer = new Timer(5000, event -> screenLayout.show(screens, MENU_SCREEN));
        introTimer.setRepeats(false);
        introTimer.start();
    }

    /** Places the maze controls, visualization, metrics, and event handlers in the window. */
    private void buildLayout() {
        JPanel appPanel = new JPanel(new BorderLayout(0, 16));
        appPanel.setBackground(GAME_BACKGROUND);
        appPanel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JLayeredPane workspace = new JLayeredPane();
        workspace.setOpaque(false);
        workspace.setLayout(null);

        BlockPanel controlPanel = new BlockPanel(PANEL_COLOR, 224);
        controlPanel.setLayout(new BorderLayout(0, 18));
        controlPanel.setBorder(BorderFactory.createEmptyBorder(20, 18, 20, 18));
        controlPanel.setPreferredSize(new Dimension(290, 500));

        JPanel controlHeading = new JPanel(new BorderLayout(0, 4));
        controlHeading.setOpaque(false);
        JLabel controlsTitle = new JLabel("CONTROLS");
        controlsTitle.setFont(new Font(UI_FONT, Font.BOLD, 20));
        controlsTitle.setForeground(TEXT_COLOR);
        JLabel controlsHint = new JLabel("Set up your next adventure");
        controlsHint.setFont(new Font(UI_FONT, Font.BOLD, 15));
        controlsHint.setForeground(MUTED_TEXT);
        controlHeading.add(controlsTitle, BorderLayout.NORTH);
        controlHeading.add(controlsHint, BorderLayout.CENTER);

        JPanel controlStack = new JPanel();
        controlStack.setOpaque(false);
        controlStack.setLayout(new BoxLayout(controlStack, BoxLayout.Y_AXIS));
        JLabel sizeLabel = new JLabel("MAZE SIZE");
        sizeLabel.setFont(new Font(UI_FONT, Font.BOLD, 15));
        sizeLabel.setForeground(TEXT_COLOR);
        sizeCombo.setFont(new Font(UI_FONT, Font.BOLD, 17));
        sizeCombo.setForeground(TEXT_COLOR);
        sizeCombo.setBackground(new Color(60, 42, 30));
        sizeCombo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        styleButton(generateButton, new Color(160, 101, 42), TEXT_COLOR);
        styleButton(bfsButton, new Color(42, 112, 132), TEXT_COLOR);
        styleButton(dfsButton, new Color(91, 73, 132), TEXT_COLOR);
        styleButton(bidirectionalButton, new Color(37, 105, 91), TEXT_COLOR);
        styleButton(greedyButton, new Color(126, 91, 43), TEXT_COLOR);
        styleButton(dijkstraButton, new Color(111, 76, 126), TEXT_COLOR);
        styleButton(aStarButton, new Color(53, 100, 145), TEXT_COLOR);
        addControl(controlStack, sizeLabel, 0);
        controlStack.add(Box.createVerticalStrut(8));
        addControl(controlStack, sizeCombo, 40);
        controlStack.add(Box.createVerticalStrut(18));
        addControl(controlStack, generateButton, 46);
        controlStack.add(Box.createVerticalStrut(7));
        addControl(controlStack, bfsButton, 40);
        controlStack.add(Box.createVerticalStrut(6));
        addControl(controlStack, dfsButton, 40);
        controlStack.add(Box.createVerticalStrut(6));
        addControl(controlStack, bidirectionalButton, 40);
        controlStack.add(Box.createVerticalStrut(6));
        addControl(controlStack, greedyButton, 40);
        controlStack.add(Box.createVerticalStrut(6));
        addControl(controlStack, dijkstraButton, 40);
        controlStack.add(Box.createVerticalStrut(6));
        addControl(controlStack, aStarButton, 40);
        controlStack.add(Box.createVerticalStrut(12));
        styleButton(musicButton, new Color(105, 62, 42), TEXT_COLOR);
        addControl(controlStack, musicButton, 42);
        controlPanel.add(controlHeading, BorderLayout.NORTH);
        controlPanel.add(controlStack, BorderLayout.CENTER);

        JPanel sidebarBottom = new JPanel();
        sidebarBottom.setOpaque(false);
        sidebarBottom.setLayout(new BoxLayout(sidebarBottom, BoxLayout.Y_AXIS));
        sidebarBottom.add(createSidebarNote());
        controlPanel.add(sidebarBottom, BorderLayout.SOUTH);

        BlockPanel board = new BlockPanel(new Color(19, 17, 16));
        board.setLayout(new BorderLayout());
        board.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        board.add(mazePanel, BorderLayout.CENTER);

        JPanel boardArea = new JPanel(new BorderLayout());
        boardArea.setOpaque(false);
        boardArea.add(board, BorderLayout.CENTER);

        BlockPanel metricsPanel = new BlockPanel(PANEL_COLOR, 224);
        metricsPanel.setLayout(new BorderLayout(0, 16));
        metricsPanel.setBorder(BorderFactory.createEmptyBorder(20, 16, 20, 16));
        metricsPanel.setPreferredSize(new Dimension(300, 400));
        JLabel metricsTitle = new JLabel("RUN STATS");
        metricsTitle.setFont(new Font(UI_FONT, Font.BOLD, 20));
        metricsTitle.setForeground(TEXT_COLOR);
        metricsPanel.add(metricsTitle, BorderLayout.NORTH);

        JPanel metricsStack = new JPanel();
        metricsStack.setOpaque(false);
        metricsStack.setLayout(new BoxLayout(metricsStack, BoxLayout.Y_AXIS));
        metricsStack.add(createMetricCard(timeLabel, new Color(102, 58, 38)));
        metricsStack.add(Box.createVerticalStrut(12));
        metricsStack.add(createMetricCard(visitedLabel, new Color(34, 79, 91)));
        metricsStack.add(Box.createVerticalStrut(12));
        metricsStack.add(createMetricCard(memoryLabel, new Color(64, 54, 91)));
        metricsStack.add(Box.createVerticalStrut(12));
        metricsStack.add(createMetricCard(pathLabel, new Color(112, 78, 28)));
        metricsStack.add(Box.createVerticalStrut(12));
        metricsStack.add(createMetricCard(pathCostLabel, new Color(91, 70, 38)));
        metricsPanel.add(metricsStack, BorderLayout.CENTER);

        JPanel playfieldBackdrop = new JPanel();
        playfieldBackdrop.setBackground(Color.BLACK);
        playfieldBackdrop.setOpaque(true);
        workspace.add(playfieldBackdrop, Integer.valueOf(0));
        workspace.add(boardArea, Integer.valueOf(100));
        workspace.add(controlPanel, Integer.valueOf(200));
        workspace.add(metricsPanel, Integer.valueOf(200));
        workspace.setPreferredSize(new Dimension(1000, 560));
        workspace.addComponentListener(new java.awt.event.ComponentAdapter() {
            /** Repositions the sidebars and maze whenever the workspace changes size. */
            @Override
            public void componentResized(java.awt.event.ComponentEvent event) {
                int width = workspace.getWidth();
                int height = workspace.getHeight();
                int margin = 8;
                int gap = 14;
                int leftWidth = controlPanel.getPreferredSize().width;
                int rightWidth = metricsPanel.getPreferredSize().width;
                int panelHeight = Math.max(0, height - margin * 2);
                int centerX = margin + leftWidth + gap;
                int rightX = width - margin - rightWidth;
                int centerWidth = Math.max(0, rightX - gap - centerX);

                playfieldBackdrop.setBounds(0, 0, width, height);
                controlPanel.setBounds(margin, margin, leftWidth, panelHeight);
                boardArea.setBounds(centerX, margin, centerWidth, panelHeight);
                metricsPanel.setBounds(rightX, margin, rightWidth, panelHeight);
                workspace.revalidate();
            }
        });

        generateButton.addActionListener(event -> {
            playSound(buttonSound);
            generateMaze((Integer) sizeCombo.getSelectedItem());
        });
        bfsButton.addActionListener(event -> {
            solve("BFS");
        });
        dfsButton.addActionListener(event -> {
            solve("DFS");
        });
        bidirectionalButton.addActionListener(event -> solve("BIDIRECTIONAL BFS"));
        greedyButton.addActionListener(event -> solve("GREEDY BEST-FIRST"));
        dijkstraButton.addActionListener(event -> solve("DIJKSTRA"));
        aStarButton.addActionListener(event -> solve("A*"));
        installMovementKeys();

        appPanel.add(workspace, BorderLayout.CENTER);
        screens.add(createIntroScreen(), INTRO_SCREEN);
        screens.add(createMainMenu(), MENU_SCREEN);
        screens.add(appPanel, GAME_SCREEN);
        setContentPane(screens);
    }

    /** Creates the title screen shown briefly when the application starts. */
    private JPanel createIntroScreen() {
        JPanel intro = new JPanel(new GridBagLayout());
        intro.setBackground(Color.BLACK);
        JLabel title = new JLabel("MAZE ESCAPE");
        title.setFont(new Font(UI_FONT, Font.BOLD, 54));
        title.setForeground(new Color(255, 205, 91));
        title.setHorizontalAlignment(JLabel.CENTER);
        intro.add(title);
        return intro;
    }

    /** Builds the start menu with maze-size selection, generation, and music controls. */
    private JPanel createMainMenu() {
        JPanel menu = new JPanel(new GridBagLayout());
        menu.setBackground(Color.BLACK);

        BlockPanel menuCard = new BlockPanel(PANEL_COLOR);
        menuCard.setLayout(new GridBagLayout());
        menuCard.setBorder(BorderFactory.createEmptyBorder(36, 36, 36, 36));
        menuCard.setPreferredSize(new Dimension(500, 470));

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setPreferredSize(new Dimension(380, 390));

        JLabel title = new JLabel("MAZE ESCAPE");
        title.setFont(new Font(UI_FONT, Font.BOLD, 34));
        title.setForeground(new Color(255, 205, 91));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel subtitle = new JLabel("A CLASSIC ARCADE CHALLENGE");
        subtitle.setFont(new Font(UI_FONT, Font.BOLD, 13));
        subtitle.setForeground(MUTED_TEXT);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel sizeLabel = new JLabel("MAZE SIZE");
        sizeLabel.setFont(new Font(UI_FONT, Font.BOLD, 15));
        sizeLabel.setForeground(TEXT_COLOR);
        sizeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        menuSizeCombo.setSelectedItem(sizeCombo.getSelectedItem());
        menuSizeCombo.setFont(new Font(UI_FONT, Font.BOLD, 18));
        menuSizeCombo.setForeground(TEXT_COLOR);
        menuSizeCombo.setBackground(new Color(60, 42, 30));
        menuSizeCombo.setPreferredSize(new Dimension(380, 50));
        menuSizeCombo.setMaximumSize(new Dimension(380, 50));
        menuSizeCombo.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton menuGenerateButton = new JButton("GENERATE MAZE");
        styleButton(menuGenerateButton, new Color(160, 101, 42), TEXT_COLOR);
        menuGenerateButton.setPreferredSize(new Dimension(380, 58));
        menuGenerateButton.setMaximumSize(new Dimension(380, 58));
        menuGenerateButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuGenerateButton.addActionListener(event -> {
            playSound(buttonSound);
            int selectedSize = (Integer) menuSizeCombo.getSelectedItem();
            sizeCombo.setSelectedItem(selectedSize);
            generateMaze(selectedSize);
            screenLayout.show(screens, GAME_SCREEN);
        });

        styleButton(menuMusicButton, new Color(105, 62, 42), TEXT_COLOR);
        menuMusicButton.setPreferredSize(new Dimension(380, 54));
        menuMusicButton.setMaximumSize(new Dimension(380, 54));
        menuMusicButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        menuMusicButton.addActionListener(event -> {
            playSound(buttonSound);
            toggleMusic();
        });

        JPanel accent = new JPanel();
        accent.setBackground(new Color(190, 133, 73));
        accent.setMaximumSize(new Dimension(72, 3));
        accent.setPreferredSize(new Dimension(72, 3));
        accent.setAlignmentX(Component.CENTER_ALIGNMENT);

        content.add(title);
        content.add(Box.createVerticalStrut(8));
        content.add(subtitle);
        content.add(Box.createVerticalStrut(16));
        content.add(accent);
        content.add(Box.createVerticalStrut(30));
        content.add(sizeLabel);
        content.add(Box.createVerticalStrut(10));
        content.add(menuSizeCombo);
        content.add(Box.createVerticalStrut(24));
        content.add(menuGenerateButton);
        content.add(Box.createVerticalStrut(14));
        content.add(menuMusicButton);
        menuCard.add(content);
        menu.add(menuCard);
        return menu;
    }

    /** Adds a full-width control to the sidebar stack. */
    private void addControl(JPanel stack, JComponent control, int height) {
        control.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (height > 0) {
            control.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        }
        stack.add(control);
    }

    /** Creates a compact legend explaining the maze's start and goal markers. */
    private JPanel createSidebarNote() {
        JPanel note = new JPanel(new BorderLayout(0, 6));
        note.setOpaque(false);
        JLabel title = new JLabel("MOVE YOURSELF");
        title.setFont(new Font(UI_FONT, Font.BOLD, 15));
        title.setForeground(TEXT_COLOR);
        JLabel description = new JLabel(
                "<html><div style='width:205px'>Use W A S D or the arrow keys to move. "
                + "Colored floors have higher travel costs.</div></html>");
        description.setFont(new Font(UI_FONT, Font.BOLD, 14));
        description.setForeground(MUTED_TEXT);
        note.add(title, BorderLayout.NORTH);
        note.add(description, BorderLayout.CENTER);
        return note;
    }

    /** Registers window-level controls so movement works even when a button has focus. */
    private void installMovementKeys() {
        bindMovementKey("UP", -1, 0);
        bindMovementKey("W", -1, 0);
        bindMovementKey("DOWN", 1, 0);
        bindMovementKey("S", 1, 0);
        bindMovementKey("LEFT", 0, -1);
        bindMovementKey("A", 0, -1);
        bindMovementKey("RIGHT", 0, 1);
        bindMovementKey("D", 0, 1);
    }

    /** Maps one keyboard key to a one-cell movement direction. */
    private void bindMovementKey(String key, int rowDelta, int colDelta) {
        String actionName = "move-" + key;
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(key), actionName);
        getRootPane().getActionMap().put(actionName, new AbstractAction() {
            /** Applies the direction associated with this key binding. */
            @Override
            public void actionPerformed(ActionEvent event) {
                movePlayer(rowDelta, colDelta);
            }
        });
    }

    /** Starts or stops the background music and updates both music controls. */
    private void toggleMusic() {
        if (musicProcess != null && musicProcess.isAlive()) {
            stopMusic();
            setMusicButtonState("Music: Off", true);
        } else {
            startMusic();
        }
    }

    /** Keeps the menu and game music buttons synchronized. */
    private void setMusicButtonState(String text, boolean enabled) {
        musicButton.setText(text);
        menuMusicButton.setText(text);
        musicButton.setEnabled(enabled);
        menuMusicButton.setEnabled(enabled);
    }

    /** Launches the looping background-music script and monitors its process. */
    private void startMusic() {
        File audioFile = new File(System.getProperty("user.dir"),
                "Trap adventure 2 world 1 OST.mp3");
        File playerScript = new File(System.getProperty("user.dir"), "play-music.ps1");
        if (!audioFile.isFile() || !playerScript.isFile()) {
            setMusicButtonState("Music: Unavailable", false);
            statusLabel.setText("Music file or player script is missing.");
            return;
        }

        File stopSignal = null;
        File pauseSignal = null;
        File duckSignal = null;
        try {
            stopSignal = createMusicSignal(".stop");
            pauseSignal = createMusicSignal(".pause");
            duckSignal = createMusicSignal(".duck");
            Process process = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-NonInteractive",
                    "-WindowStyle",
                    "Hidden",
                    "-STA",
                    "-ExecutionPolicy",
                    "Bypass",
                    "-File",
                    playerScript.getAbsolutePath(),
                    audioFile.getAbsolutePath(),
                    stopSignal.getAbsolutePath(),
                    pauseSignal.getAbsolutePath(),
                    duckSignal.getAbsolutePath(),
                    Long.toString(getCurrentJvmProcessId()),
                    Long.toString(ManagementFactory.getRuntimeMXBean().getStartTime()))
                    .redirectErrorStream(true)
                    .start();
            musicProcess = process;
            musicStopSignal = stopSignal;
            musicPauseSignal = pauseSignal;
            musicDuckSignal = duckSignal;
            setMusicButtonState("Music: On", true);
            applySearchMusicDuck();
            monitorMusic(process);
        } catch (IOException exception) {
            deleteMusicSignal(stopSignal);
            deleteMusicSignal(pauseSignal);
            deleteMusicSignal(duckSignal);
            setMusicButtonState("Music: Off", true);
            statusLabel.setText("Could not start background music: "
                    + exception.getMessage());
        }
    }

    /** Returns the current JVM process ID for the external music player's lifetime check. */
    private long getCurrentJvmProcessId() throws IOException {
        String runtimeName = ManagementFactory.getRuntimeMXBean().getName();
        int separator = runtimeName.indexOf('@');
        if (separator <= 0) {
            throw new IOException("Could not determine the Java process ID.");
        }
        try {
            return Long.parseLong(runtimeName.substring(0, separator));
        } catch (NumberFormatException exception) {
            throw new IOException("Could not determine the Java process ID.", exception);
        }
    }

    /** Reserves a unique temporary-file path used to signal the audio script. */
    private File createMusicSignal(String suffix) throws IOException {
        File signal = File.createTempFile("maze-music-", suffix);
        if (!signal.delete()) {
            throw new IOException("Could not prepare music signal: " + suffix);
        }
        return signal;
    }

    /** Reads the music process output off the UI thread and reports its termination. */
    private void monitorMusic(Process process) {
        Thread monitor = new Thread(() -> {
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (output.length() > 0) {
                        output.append(' ');
                    }
                    output.append(line.trim());
                }
                int exitCode = process.waitFor();
                if (musicProcess == process) {
                    SwingUtilities.invokeLater(() -> {
                        musicProcess = null;
                        setMusicButtonState("Music: Off", true);
                        statusLabel.setText("Background music stopped: "
                                + (output.length() == 0 ? "player exited (" + exitCode + ")"
                                        : output.toString()));
                    });
                }
            } catch (IOException exception) {
                if (musicProcess == process) {
                    SwingUtilities.invokeLater(() -> statusLabel.setText(
                            "Could not read background music status: "
                                    + exception.getMessage()));
                }
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }, "music-process-monitor");
        monitor.setDaemon(true);
        monitor.start();
    }

    /** Signals the background player to stop, then forcibly ends it if it times out. */
    private void stopMusic() {
        Process process = musicProcess;
        File stopSignal = musicStopSignal;
        File pauseSignal = musicPauseSignal;
        File duckSignal = musicDuckSignal;
        musicProcess = null;
        musicStopSignal = null;
        musicPauseSignal = null;
        musicDuckSignal = null;
        activeSearchDuckSignal = null;
        if (process == null) {
            deleteMusicSignal(pauseSignal);
            deleteMusicSignal(duckSignal);
            return;
        }

        try {
            if (stopSignal != null && !stopSignal.createNewFile()) {
                throw new IOException("Could not signal the music player to stop.");
            }
            if (!process.waitFor(500, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                process.waitFor(1, TimeUnit.SECONDS);
            }
        } catch (IOException exception) {
            statusLabel.setText("Could not stop background music cleanly: "
                    + exception.getMessage());
            process.destroyForcibly();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        } finally {
            deleteMusicSignal(stopSignal);
            deleteMusicSignal(pauseSignal);
            deleteMusicSignal(duckSignal);
        }
    }

    /** Pauses background music while the completion sound is playing, when possible. */
    private File pauseMusicForCompletion() {
        File pauseSignal = musicPauseSignal;
        Process process = musicProcess;
        if (pauseSignal == null || process == null || !process.isAlive()) {
            return null;
        }
        try {
            if (!pauseSignal.createNewFile()) {
                throw new IOException("Could not pause background music.");
            }
            return pauseSignal;
        } catch (IOException exception) {
            statusLabel.setText("Could not pause background music: "
                    + exception.getMessage());
            return null;
        }
    }

    /** Starts the one-shot completion sound and ties its lifetime to the music pause. */
    private Process startCompletionSound(File pauseSignal) {
        File audioFile = new File(System.getProperty("user.home"),
                "Downloads\\pokemon-red_blue_yellow-level-up-sound-effect.mp3");
        File playerScript = new File(System.getProperty("user.dir"),
                "play-sound-effect.ps1");
        if (!audioFile.isFile() || !playerScript.isFile()) {
            statusLabel.setText("Completion sound or sound player script is missing.");
            return null;
        }

        File stopSignal = null;
        try {
            stopSignal = createMusicSignal(".sfx-stop");
            Process process = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-NonInteractive",
                    "-WindowStyle",
                    "Hidden",
                    "-STA",
                    "-ExecutionPolicy",
                    "Bypass",
                    "-File",
                    playerScript.getAbsolutePath(),
                    audioFile.getAbsolutePath(),
                    stopSignal.getAbsolutePath())
                    .redirectErrorStream(true)
                    .start();
            completionSoundProcess = process;
            completionSoundStopSignal = stopSignal;
            monitorCompletionSound(process, stopSignal, pauseSignal);
            return process;
        } catch (IOException exception) {
            deleteMusicSignal(stopSignal);
            statusLabel.setText("Could not start completion sound: "
                    + exception.getMessage());
            return null;
        }
    }

    /** Monitors completion-sound playback and removes its temporary signal files. */
    private void monitorCompletionSound(Process process, File stopSignal, File pauseSignal) {
        Thread monitor = new Thread(() -> {
            StringBuilder output = new StringBuilder();
            int exitCode = -1;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (output.length() > 0) {
                        output.append(' ');
                    }
                    output.append(line.trim());
                }
                exitCode = process.waitFor();
            } catch (IOException exception) {
                output.append(exception.getMessage());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                output.append("Playback monitor interrupted.");
            }

            final int result = exitCode;
            final String details = output.toString();
            SwingUtilities.invokeLater(() -> {
                if (completionSoundProcess == process) {
                    completionSoundProcess = null;
                    completionSoundStopSignal = null;
                    if (result != 0) {
                        statusLabel.setText("Completion sound playback failed: "
                                + (details.isEmpty() ? "player exited (" + result + ")"
                                        : details));
                    }
                }
                deleteMusicSignal(stopSignal);
                if (musicPauseSignal == pauseSignal) {
                    deleteMusicSignal(pauseSignal);
                }
            });
        }, "completion-sound-monitor");
        monitor.setDaemon(true);
        monitor.start();
    }

    /** Requests completion-sound shutdown and cleans up its stop signal. */
    private void stopCompletionSound() {
        Process process = completionSoundProcess;
        File stopSignal = completionSoundStopSignal;
        completionSoundProcess = null;
        completionSoundStopSignal = null;
        if (process == null) {
            return;
        }
        try {
            if (stopSignal != null && !stopSignal.createNewFile()) {
                throw new IOException("Could not signal the completion sound to stop.");
            }
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly();
            }
        } catch (IOException exception) {
            process.destroyForcibly();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            process.destroyForcibly();
        } finally {
            deleteMusicSignal(stopSignal);
        }
    }

    /** Removes an audio-control signal file and reports a cleanup failure in the UI. */
    private void deleteMusicSignal(File signal) {
        if (signal != null && signal.exists() && !signal.delete()) {
            SwingUtilities.invokeLater(() ->
                    statusLabel.setText("Could not remove a temporary music signal."));
        }
    }

    /** Plays the selected search cue in a loop and lowers the background music. */
    private void startAlgorithmLoop(String algorithm) {
        stopAlgorithmLoop();
        if ("BFS".equals(algorithm)) {
            activeSearchSound = bfsSearchSound;
        } else if ("DFS".equals(algorithm)) {
            activeSearchSound = dfsSearchSound;
        } else if ("BIDIRECTIONAL BFS".equals(algorithm)) {
            activeSearchSound = bidirectionalSearchSound;
        } else if ("GREEDY BEST-FIRST".equals(algorithm)) {
            activeSearchSound = greedySearchSound;
        } else if ("DIJKSTRA".equals(algorithm)) {
            activeSearchSound = dijkstraSearchSound;
        } else {
            activeSearchSound = aStarSearchSound;
        }
        if (activeSearchSound != null) {
            activeSearchSound.stop();
            activeSearchSound.setFramePosition(0);
            activeSearchSound.loop(Clip.LOOP_CONTINUOUSLY);
        }

        applySearchMusicDuck();
    }

    /** Creates the ducking signal when search audio overlaps active background music. */
    private void applySearchMusicDuck() {
        if (activeSearchSound == null) {
            return;
        }
        File duckSignal = musicDuckSignal;
        if (duckSignal != null && musicProcess != null && musicProcess.isAlive()
                && activeSearchDuckSignal != duckSignal) {
            try {
                if (!duckSignal.exists() && !duckSignal.createNewFile()) {
                    throw new IOException("Could not lower background music volume.");
                }
                activeSearchDuckSignal = duckSignal;
            } catch (IOException exception) {
                activeSearchDuckSignal = null;
                statusLabel.setText("Could not lower background music volume: "
                        + exception.getMessage());
            }
        }
    }

    /** Stops the search cue and restores the background-music volume. */
    private void stopAlgorithmLoop() {
        if (activeSearchSound != null) {
            activeSearchSound.stop();
            activeSearchSound.setFramePosition(0);
            activeSearchSound = null;
        }
        File duckSignal = activeSearchDuckSignal;
        activeSearchDuckSignal = null;
        if (duckSignal != null && musicDuckSignal == duckSignal) {
            deleteMusicSignal(duckSignal);
        }
    }

    /** Prepares the movement, button, and algorithm audio clips. */
    private void initializeMovementSound() {
        movementSound = createToneClip(520, 780, 65, 8500);
        buttonSound = createToneClip(780, 540, 55, 6500);
        bfsSound = createArcadeCueClip(new int[] {480, 720, 520, 800});
        dfsSound = createArcadeCueClip(new int[] {760, 540, 680, 440});
        bfsSearchSound = createArcadeCueClip(new int[] {600, 760, 880, 720});
        dfsSearchSound = createArcadeCueClip(new int[] {760, 620, 500, 680});
        bidirectionalSearchSound = createArcadeCueClip(new int[] {440, 660, 880, 660});
        greedySearchSound = createArcadeCueClip(new int[] {880, 660, 740, 520});
        dijkstraSearchSound = createArcadeCueClip(new int[] {520, 620, 720, 820});
        aStarSearchSound = createArcadeCueClip(new int[] {660, 880, 740, 990});
    }

    /** Synthesizes a short sequence of notes and returns it as an audio clip. */
    private Clip createArcadeCueClip(int[] notes) {
        float sampleRate = 22050;
        int samplesPerNote = (int) (sampleRate * 0.075);
        int sampleCount = samplesPerNote * notes.length;
        byte[] samples = new byte[sampleCount * 2];
        for (int i = 0; i < sampleCount; i++) {
            int noteIndex = i / samplesPerNote;
            int sampleInNote = i % samplesPerNote;
            double progress = (double) sampleInNote / samplesPerNote;
            double envelope = Math.min(1, progress * 12) * (1 - progress);
            short sample = (short) (Math.sin(
                    2 * Math.PI * notes[noteIndex] * sampleInNote / sampleRate)
                    * envelope * 8500);
            samples[i * 2] = (byte) sample;
            samples[i * 2 + 1] = (byte) (sample >> 8);
        }

        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        Clip clip = null;
        try (AudioInputStream audio = new AudioInputStream(
                new ByteArrayInputStream(samples), format, sampleCount)) {
            clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (LineUnavailableException | IOException exception) {
            if (clip != null) {
                clip.close();
            }
            statusLabel.setText("Sound effect unavailable: " + exception.getMessage());
            return null;
        }
    }

    /** Synthesizes a single fading tone whose pitch moves between two frequencies. */
    private Clip createToneClip(double startFrequency, double endFrequency,
                                int durationMillis, int amplitude) {
        float sampleRate = 22050;
        int sampleCount = (int) (sampleRate * durationMillis / 1000);
        byte[] samples = new byte[sampleCount * 2];
        for (int i = 0; i < sampleCount; i++) {
            double progress = (double) i / sampleCount;
            double frequency = startFrequency + (endFrequency - startFrequency) * progress;
            double envelope = 1 - progress;
            short sample = (short) (Math.sin(2 * Math.PI * frequency * i / sampleRate)
                    * envelope * amplitude);
            samples[i * 2] = (byte) sample;
            samples[i * 2 + 1] = (byte) (sample >> 8);
        }

        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        Clip clip = null;
        try (AudioInputStream audio = new AudioInputStream(
                new ByteArrayInputStream(samples), format, sampleCount)) {
            clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        } catch (LineUnavailableException | IOException exception) {
            if (clip != null) {
                clip.close();
            }
            statusLabel.setText("Sound effect unavailable: " + exception.getMessage());
            return null;
        }
    }

    /** Plays the short sound used for player movement. */
    private void playMovementSound() {
        playSound(movementSound);
    }

    /** Plays a clip from its beginning and stops competing short effects. */
    private void playSound(Clip sound) {
        if (sound != null) {
            Clip[] sounds = {movementSound, buttonSound, bfsSound, dfsSound,
                    bfsSearchSound, dfsSearchSound, bidirectionalSearchSound,
                    greedySearchSound, dijkstraSearchSound, aStarSearchSound};
            for (Clip other : sounds) {
                if (other != null && other != sound && other.isRunning()) {
                    other.stop();
                }
            }
            if (sound.isRunning()) {
                sound.stop();
            }
            sound.setFramePosition(0);
            sound.start();
        }
    }

    /** Closes an initialized audio clip and safely ignores an unavailable clip. */
    private void closeSound(Clip sound) {
        if (sound != null) {
            sound.close();
        }
    }

    /** Pauses play and displays the completion dialog with all measured searches. */
    private void showMazeCompleted() {
        mazeCompleted = true;
        statusLabel.setText("MAZE COMPLETED!!!");
        File pauseSignal = pauseMusicForCompletion();
        if (startCompletionSound(pauseSignal) == null && pauseSignal != null) {
            deleteMusicSignal(pauseSignal);
        }

        JDialog dialog = new JDialog(this, "MAZE COMPLETED!!!", true);
        dialog.setUndecorated(true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        BlockPanel content = new BlockPanel(PANEL_COLOR);
        content.setLayout(new BorderLayout(0, 22));
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 22, 28));
        content.setPreferredSize(new Dimension(1180, 590));

        JPanel header = new JPanel(new BorderLayout(18, 0));
        header.setOpaque(false);
        header.add(new PixelStarPanel(), BorderLayout.WEST);
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("MAZE COMPLETED!!!");
        title.setFont(new Font(UI_FONT, Font.BOLD, 30));
        title.setForeground(new Color(255, 205, 91));
        String completionMessage = "MANUAL".equals(completionMethod)
                ? "YOU FOUND YOUR WAY OUT!" : completionMethod + " FOUND THE EXIT!";
        JLabel subtitle = new JLabel(completionMessage
                + "  |  MAZE " + maze.length + " x " + maze[0].length);
        subtitle.setFont(new Font(UI_FONT, Font.BOLD, 16));
        subtitle.setForeground(MUTED_TEXT);
        heading.add(Box.createVerticalGlue());
        heading.add(title);
        heading.add(Box.createVerticalStrut(8));
        heading.add(subtitle);
        heading.add(Box.createVerticalGlue());
        header.add(heading, BorderLayout.CENTER);
        content.add(header, BorderLayout.NORTH);

        JPanel comparison = new JPanel(new GridLayout(ALGORITHMS.length + 1, 6, 8, 8));
        comparison.setOpaque(false);
        comparison.add(createComparisonCell("ALGORITHM", new Color(50, 39, 31), true));
        comparison.add(createComparisonCell("TIME", new Color(50, 39, 31), true));
        comparison.add(createComparisonCell("VISITED", new Color(50, 39, 31), true));
        comparison.add(createComparisonCell("ALLOCATED", new Color(50, 39, 31), true));
        comparison.add(createComparisonCell("STEPS", new Color(50, 39, 31), true));
        comparison.add(createComparisonCell("COST", new Color(50, 39, 31), true));
        Color[] algorithmColors = {
            new Color(42, 112, 132), new Color(91, 73, 132), new Color(37, 105, 91),
            new Color(126, 91, 43), new Color(111, 76, 126), new Color(53, 100, 145)
        };
        for (int index = 0; index < ALGORITHMS.length; index++) {
            String algorithm = ALGORITHMS[index];
            RunResult result = runResults.get(algorithm);
            comparison.add(createComparisonCell(algorithm, algorithmColors[index], true));
            comparison.add(createComparisonCell(comparisonMetric(result, "time"),
                    new Color(25, 21, 18), false));
            comparison.add(createComparisonCell(comparisonMetric(result, "visited"),
                    new Color(25, 21, 18), false));
            comparison.add(createComparisonCell(comparisonMetric(result, "memory"),
                    new Color(25, 21, 18), false));
            comparison.add(createComparisonCell(comparisonMetric(result, "path"),
                    new Color(25, 21, 18), false));
            comparison.add(createComparisonCell(comparisonMetric(result, "cost"),
                    new Color(25, 21, 18), false));
        }
        content.add(comparison, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout(0, 12));
        actions.setOpaque(false);
        JLabel message = new JLabel("Great run. Ready for another?");
        message.setFont(new Font(UI_FONT, Font.BOLD, 15));
        message.setForeground(MUTED_TEXT);
        JPanel sizePicker = new JPanel(new java.awt.FlowLayout(
                java.awt.FlowLayout.LEFT, 8, 0));
        sizePicker.setOpaque(false);
        JLabel sizePrompt = new JLabel("NEXT MAZE SIZE");
        sizePrompt.setFont(new Font(UI_FONT, Font.BOLD, 14));
        sizePrompt.setForeground(TEXT_COLOR);
        JComboBox<Integer> nextSizeCombo = new JComboBox<Integer>(
                new Integer[] {5, 10, 20, 30, 50});
        nextSizeCombo.setSelectedItem(sizeCombo.getSelectedItem());
        nextSizeCombo.setFont(new Font(UI_FONT, Font.BOLD, 16));
        nextSizeCombo.setForeground(TEXT_COLOR);
        nextSizeCombo.setBackground(new Color(60, 42, 30));
        sizePicker.add(sizePrompt);
        sizePicker.add(nextSizeCombo);

        JPanel buttons = new JPanel(new java.awt.FlowLayout(
                java.awt.FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        JButton restartButton = new JButton("RESTART");
        JButton regenerateButton = new JButton("GENERATE NEW MAZE");
        JButton closeButton = new JButton("CLOSE");
        styleButton(restartButton, new Color(42, 112, 132), TEXT_COLOR);
        styleButton(regenerateButton, new Color(63, 107, 62), TEXT_COLOR);
        styleButton(closeButton, new Color(105, 62, 42), TEXT_COLOR);
        restartButton.addActionListener(event -> {
            playSound(buttonSound);
            dialog.dispose();
            restartMaze();
        });
        regenerateButton.addActionListener(event -> {
            playSound(buttonSound);
            Integer selectedSize = (Integer) nextSizeCombo.getSelectedItem();
            sizeCombo.setSelectedItem(selectedSize);
            dialog.dispose();
            generateMaze(selectedSize);
        });
        closeButton.addActionListener(event -> {
            playSound(buttonSound);
            dialog.dispose();
        });
        buttons.add(restartButton);
        buttons.add(regenerateButton);
        buttons.add(closeButton);
        actions.add(message, BorderLayout.NORTH);
        actions.add(sizePicker, BorderLayout.CENTER);
        actions.add(buttons, BorderLayout.SOUTH);
        content.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(content);
        dialog.getRootPane().setDefaultButton(closeButton);
        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /** Creates one styled label cell for the algorithm comparison table. */
    private JPanel createComparisonCell(String text, Color background, boolean heading) {
        JPanel cell = new JPanel(new BorderLayout());
        cell.setBackground(background);
        cell.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        JLabel value = new JLabel(text, JLabel.CENTER);
        value.setFont(new Font(UI_FONT, Font.BOLD, heading ? 14 : 16));
        value.setForeground("N/A".equals(text) ? MUTED_TEXT : TEXT_COLOR);
        cell.add(value, BorderLayout.CENTER);
        return cell;
    }

    /** Formats a measured search result for the comparison table. */
    private String comparisonMetric(RunResult result, String metric) {
        if (result == null) {
            return "N/A";
        }
        if ("time".equals(metric)) {
            return String.format("%.3f ms", result.executionTimeNanos / 1_000_000.0);
        }
        if ("visited".equals(metric)) {
            return Integer.toString(result.visitedCount);
        }
        if ("memory".equals(metric)) {
            return String.format("%.3f KB", result.allocatedMemoryBytes / 1024.0);
        }
        if ("path".equals(metric)) {
            return Integer.toString(result.found ? result.path.size() : 0);
        }
        if ("cost".equals(metric)) {
            return result.found ? Integer.toString(result.totalCost) : "0";
        }
        throw new IllegalArgumentException("Unknown comparison metric: " + metric);
    }

    /** Extracts a metric label's value, returning N/A when it has not been measured. */
    private String metricValue(JLabel metric) {
        String text = metric.getText();
        int separator = text.indexOf(':');
        if (separator < 0 || separator == text.length() - 1) {
            return "N/A";
        }
        String value = text.substring(separator + 1).trim();
        return value.isEmpty() || "--".equals(value) ? "N/A" : value;
    }

    /** Applies the arcade color, typography, spacing, and cursor to a control button. */
    private void styleButton(JButton button, Color background, Color foreground) {
        button.setFont(new Font(UI_FONT, Font.BOLD, 16));
        button.setForeground(foreground);
        button.setBackground(background);
        button.setFocusPainted(false);
        button.setBorderPainted(false);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        button.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));
    }

    /** Creates a square arcade card containing one performance metric label. */
    private JPanel createMetricCard(JLabel label, Color color) {
        BlockPanel card = new BlockPanel(color);
        card.setLayout(new BorderLayout(0, 7));
        card.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        String text = label.getText();
        int separator = text.indexOf(':');
        String titleText = separator < 0 ? text : text.substring(0, separator);
        JLabel title = new JLabel(titleText.toUpperCase());
        title.setFont(new Font(UI_FONT, Font.BOLD, 12));
        title.setForeground(new Color(255, 224, 178));
        JLabel value = new JLabel(metricValue(label));
        value.setFont(new Font(UI_FONT, Font.BOLD, 16));
        value.setForeground(TEXT_COLOR);
        label.addPropertyChangeListener("text",
                event -> value.setText(metricValue(label)));
        card.add(title, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setPreferredSize(new Dimension(250, 76));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        return card;
    }

    /** Generates a maze and weighted terrain of the selected size, then resets the display. */
    private void generateMaze(int size) {
        stopAnimation();
        mazeCompleted = false;
        completionMethod = "MANUAL";
        runResults.clear();
        maze = MazeGenerator.generate(size);
        terrainCosts = MazeGenerator.generateTerrainCosts(maze);
        Point start = findMarker('S');
        Point exit = findMarker('E');
        mazePanel.setMaze(maze, terrainCosts, start, exit, null, null);
        clearMetrics();
        statusLabel.setText("Maze generated: " + size + "x" + size
                + " - use WASD or arrow keys to find the exit.");
    }

    /** Restarts the current maze without changing its layout. */
    private void restartMaze() {
        stopAnimation();
        mazeCompleted = false;
        completionMethod = "MANUAL";
        runResults.clear();
        mazePanel.setMaze(maze, terrainCosts, findMarker('S'), findMarker('E'), null, null);
        clearMetrics();
        statusLabel.setText("Maze restarted: " + maze.length + "x" + maze[0].length
                + " - use WASD or arrow keys to find the exit.");
    }

    /** Resets the metric labels before a new search begins. */
    private void clearMetrics() {
        timeLabel.setText("Execution Time: --");
        visitedLabel.setText("Visited Cells: --");
        memoryLabel.setText("Memory Allocated: --");
        pathLabel.setText("Path Length: --");
        pathCostLabel.setText("Path Cost: --");
    }

    /** Runs the selected search in a background worker and starts its animation. */
    private void solve(String algorithm) {
        if (maze == null || isBusy()) {
            return;
        }

        // Search off the Swing event thread so the window remains responsive.
        stopAnimation();
        startAlgorithmLoop(algorithm);
        clearMetrics();
        generateButton.setEnabled(false);
        bfsButton.setEnabled(false);
        setControlsEnabled(false);
        statusLabel.setText(algorithm + " is calculating...");
        repaint();

        activeWorker = new SwingWorker<RunResult, Void>() {
            @Override
            /** Warms up the search and returns median time and allocation measurements. */
            protected RunResult doInBackground() {
                return benchmarkSearch(algorithm, maze, terrainCosts,
                        findMarker('S'), findMarker('E'));
            }

            @Override
            /** Handles the completed search and reports worker errors in the window. */
            protected void done() {
                try {
                    RunResult result = get();
                    runResults.put(algorithm, result);
                    animateResult(algorithm, result);
                } catch (Exception exception) {
                    stopAlgorithmLoop();
                    statusLabel.setText("An error occurred: " + exception.getMessage());
                    enableControls();
                }
            }
        };
        activeWorker.execute();
    }

    /** Moves the player one open cell, if a search or animation is not in progress. */
    private void movePlayer(int rowDelta, int colDelta) {
        if (maze == null || mazeCompleted || isBusy()) {
            return;
        }

        Point current = mazePanel.getPlayer();
        int nextRow = current.row + rowDelta;
        int nextCol = current.col + colDelta;
        if (nextRow < 0 || nextRow >= maze.length
                || nextCol < 0 || nextCol >= maze[0].length
                || maze[nextRow][nextCol] == '#') {
            statusLabel.setText("A wall is in the way - try another direction.");
            return;
        }

        Point next = new Point(nextRow, nextCol);
        mazePanel.setPlayer(next);
        playMovementSound();
        if (maze[nextRow][nextCol] == 'E') {
            completionMethod = "MANUAL";
            showMazeCompleted();
        } else {
            statusLabel.setText("Keep going - use WASD or the arrow keys to reach the exit.");
        }
    }

    /** Reports whether search or either animation timer is still active. */
    private boolean isBusy() {
        return (activeWorker != null && !activeWorker.isDone())
                || (animationTimer != null && animationTimer.isRunning())
                || (pathWalkTimer != null && pathWalkTimer.isRunning());
    }

    /** Animates visited cells, displays the final path, and updates the search metrics. */
    private void animateResult(String algorithm, RunResult result) {
        completionMethod = algorithm;
        List<Point> visitedOrder = result.visitedOrder;
        List<Point> path = result.path;

        Set<Integer> visited = new HashSet<Integer>();
        Set<Integer> finalPath = new HashSet<Integer>();
        if (!path.isEmpty()) {
            for (Point point : path) {
                finalPath.add(point.row * maze[0].length + point.col);
            }
        }

        Set<Integer> animationPath = new HashSet<Integer>();
        if (visitedOrder.size() > 0) {
            statusLabel.setText(algorithm + " exploring... 0/" + visitedOrder.size());
        }
        final int[] indexHolder = new int[] {0};

        mazePanel.setAnimationState(
                visited, animationPath, findMarker('S'), findMarker('E'));

        // Larger mazes use a shorter delay to keep the animation practical.
        int delay = maze.length >= 50 ? 2 : (maze.length >= 30 ? 4 : (maze.length >= 20 ? 6 : 10));
        animationTimer = new Timer(delay, null);
        animationTimer.addActionListener(event -> {
            int currentIndex = indexHolder[0];
            if (currentIndex < visitedOrder.size()) {
                Point point = visitedOrder.get(currentIndex);
                visited.add(point.row * maze[0].length + point.col);
                indexHolder[0]++;
                statusLabel.setText(algorithm + " exploring... "
                        + indexHolder[0] + "/" + visitedOrder.size());
                mazePanel.repaint();
                return;
            }

            ((Timer) event.getSource()).stop();
            stopAlgorithmLoop();
            visited.clear();
            for (Point point : visitedOrder) {
                visited.add(point.row * maze[0].length + point.col);
            }
            mazePanel.setAnimationState(
                    visited, finalPath, findMarker('S'), findMarker('E'));

            timeLabel.setText(String.format("Execution Time: %.3f ms",
                    result.executionTimeNanos / 1_000_000.0));
            visitedLabel.setText("Visited Cells: " + result.visitedCount);
            memoryLabel.setText(String.format("Memory Allocated: %.3f KB",
                    result.allocatedMemoryBytes / 1024.0));
            pathLabel.setText("Path Length: " + (result.found ? result.path.size() : 0));
            pathCostLabel.setText("Path Cost: " + (result.found ? result.totalCost : 0));
            if (result.found) {
                statusLabel.setText("MAZE COMPLETED!!!");
            } else {
                statusLabel.setText(algorithm + " complete - no path found.");
            }
            mazePanel.repaint();
            if (result.found) {
                animatePlayerAlongPath(path);
            } else {
                enableControls();
            }
        });
        animationTimer.start();
    }

    /** Moves the player along a solved route and opens the completion dialog at its end. */
    private void animatePlayerAlongPath(List<Point> path) {
        if (path.isEmpty()) {
            enableControls();
            showMazeCompleted();
            return;
        }
        statusLabel.setText("Following the solved path to the exit...");
        final int[] pathIndex = new int[] {1};
        int delay = maze.length >= 50 ? 12
                : maze.length >= 30 ? 20
                : maze.length >= 20 ? 35 : 70;
        pathWalkTimer = new Timer(delay, event -> {
            if (pathIndex[0] >= path.size()) {
                ((Timer) event.getSource()).stop();
                pathWalkTimer = null;
                enableControls();
                showMazeCompleted();
                return;
            }

            mazePanel.setPlayer(path.get(pathIndex[0]));
            if (delay >= 30 || pathIndex[0] % 4 == 0) {
                playMovementSound();
            }
            pathIndex[0]++;
        });
        pathWalkTimer.start();
    }

    /** Stops any active search animation and restores the control buttons. */
    private void stopAnimation() {
        if (animationTimer != null && animationTimer.isRunning()) {
            animationTimer.stop();
        }
        if (pathWalkTimer != null && pathWalkTimer.isRunning()) {
            pathWalkTimer.stop();
            pathWalkTimer = null;
        }
        stopAlgorithmLoop();
        enableControls();
    }

    /** Enables the buttons used to generate and solve mazes. */
    private void enableControls() {
        setControlsEnabled(true);
    }

    /** Enables or disables maze generation and all search buttons together. */
    private void setControlsEnabled(boolean enabled) {
        generateButton.setEnabled(enabled);
        bfsButton.setEnabled(enabled);
        dfsButton.setEnabled(enabled);
        bidirectionalButton.setEnabled(enabled);
        greedyButton.setEnabled(enabled);
        dijkstraButton.setEnabled(enabled);
        aStarButton.setEnabled(enabled);
    }

    /** Finds and returns the grid coordinates of the requested marker. */
    private Point findMarker(char marker) {
        for (int row = 0; row < maze.length; row++) {
            for (int col = 0; col < maze[0].length; col++) {
                if (maze[row][col] == marker) {
                    return new Point(row, col);
                }
            }
        }
        return null;
    }

    /** Warms up the search and reports median elapsed time and allocated bytes. */
    private static RunResult benchmarkSearch(String algorithm, char[][] maze,
                                             int[][] terrainCosts, Point start, Point exit) {
        ThreadMXBean allocationBean = getAllocationBean();
        long threadId = Thread.currentThread().getId();
        for (int run = 0; run < SEARCH_TIMING_WARMUP_RUNS; run++) {
            runSearch(algorithm, maze, terrainCosts, start, exit);
        }

        long[] timeSamples = new long[SEARCH_TIMING_SAMPLE_RUNS];
        long[] allocationSamples = new long[SEARCH_TIMING_SAMPLE_RUNS];
        RunResult result = null;
        for (int run = 0; run < SEARCH_TIMING_SAMPLE_RUNS; run++) {
            long allocatedBefore = allocationBean.getThreadAllocatedBytes(threadId);
            result = runSearch(algorithm, maze, terrainCosts, start, exit);
            allocationSamples[run] = allocationBean.getThreadAllocatedBytes(threadId)
                    - allocatedBefore;
            timeSamples[run] = result.executionTimeNanos;
        }

        Arrays.sort(timeSamples);
        Arrays.sort(allocationSamples);
        int medianIndex = SEARCH_TIMING_SAMPLE_RUNS / 2;
        return new RunResult(result.visitedCount, timeSamples[medianIndex],
                allocationSamples[medianIndex], result.visitedOrder,
                result.path, result.found, result.totalCost);
    }

    /** Returns the JVM bean used to measure allocations on the current search thread. */
    private static ThreadMXBean getAllocationBean() {
        java.lang.management.ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        if (!(threadBean instanceof ThreadMXBean)) {
            throw new IllegalStateException(
                    "This JVM does not support per-thread allocated-memory measurements.");
        }

        ThreadMXBean allocationBean = (ThreadMXBean) threadBean;
        if (!allocationBean.isThreadAllocatedMemorySupported()) {
            throw new IllegalStateException(
                    "This JVM does not support per-thread allocated-memory measurements.");
        }
        if (!allocationBean.isThreadAllocatedMemoryEnabled()) {
            allocationBean.setThreadAllocatedMemoryEnabled(true);
        }
        return allocationBean;
    }

    /** Dispatches a search run for the selected algorithm. */
    private static RunResult runSearch(String algorithm, char[][] maze,
                                       int[][] terrainCosts, Point start, Point exit) {
        if ("BFS".equals(algorithm)) {
            return solveBFS(maze, terrainCosts, start, exit);
        }
        if ("DFS".equals(algorithm)) {
            return solveDFS(maze, terrainCosts, start, exit);
        }
        if ("BIDIRECTIONAL BFS".equals(algorithm)) {
            return solveBidirectionalBFS(maze, terrainCosts, start, exit);
        }
        if ("GREEDY BEST-FIRST".equals(algorithm)) {
            return solvePrioritySearch(maze, terrainCosts, start, exit, true, false);
        }
        if ("DIJKSTRA".equals(algorithm)) {
            return solvePrioritySearch(maze, terrainCosts, start, exit, false, false);
        }
        if ("A*".equals(algorithm)) {
            return solvePrioritySearch(maze, terrainCosts, start, exit, false, true);
        }
        throw new IllegalArgumentException("Unknown search algorithm: " + algorithm);
    }

    /** Searches the maze breadth-first and returns its visited order, path, and metrics. */
    private static RunResult solveBFS(char[][] maze, int[][] terrainCosts,
                                      Point start, Point exit) {
        long startTime = System.nanoTime();
        int rows = maze.length;
        int cols = maze[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int[][] parent = createParentGrid(rows, cols);

        // A FIFO queue explores cells by distance, so the first found path is shortest.
        Queue<Point> queue = new ArrayDeque<Point>();
        List<Point> visitedOrder = new ArrayList<Point>();
        queue.add(start);
        visited[start.row][start.col] = true;
        boolean found = false;

        while (!queue.isEmpty()) {
            Point current = queue.remove();
            visitedOrder.add(current);
            if (current.row == exit.row && current.col == exit.col) {
                found = true;
                break;
            }
            for (Point next : neighbors(current, rows, cols)) {
                if (!visited[next.row][next.col] && maze[next.row][next.col] != '#') {
                    visited[next.row][next.col] = true;
                    parent[next.row][next.col] = encode(current.row, current.col, cols);
                    queue.add(next);
                }
            }
        }

        List<Point> path = found
                ? reconstructPath(start, exit, parent, cols) : new ArrayList<Point>();
        return createRunResult(startTime, visitedOrder, path, found, terrainCosts);
    }

    /** Searches the maze depth-first and returns its visited order, path, and metrics. */
    private static RunResult solveDFS(char[][] maze, int[][] terrainCosts,
                                      Point start, Point exit) {
        long startTime = System.nanoTime();
        int rows = maze.length;
        int cols = maze[0].length;
        boolean[][] visited = new boolean[rows][cols];
        int[][] parent = createParentGrid(rows, cols);

        // A LIFO stack follows one branch deeply before returning to alternatives.
        Stack<SearchFrame> stack = new Stack<SearchFrame>();
        List<Point> visitedOrder = new ArrayList<Point>();
        visited[start.row][start.col] = true;
        stack.push(new SearchFrame(start, neighbors(start, rows, cols)));
        visitedOrder.add(start);
        boolean found = false;

        while (!stack.isEmpty()) {
            SearchFrame frame = stack.peek();
            Point current = frame.point;
            if (current.row == exit.row && current.col == exit.col) {
                found = true;
                break;
            }
            if (frame.nextNeighbor >= frame.neighbors.size()) {
                stack.pop();
                continue;
            }

            Point next = frame.neighbors.get(frame.nextNeighbor++);
            if (!visited[next.row][next.col] && maze[next.row][next.col] != '#') {
                visited[next.row][next.col] = true;
                parent[next.row][next.col] = encode(current.row, current.col, cols);
                visitedOrder.add(next);
                stack.push(new SearchFrame(next, neighbors(next, rows, cols)));
            }
        }

        List<Point> path = found
                ? reconstructPath(start, exit, parent, cols) : new ArrayList<Point>();
        return createRunResult(startTime, visitedOrder, path, found, terrainCosts);
    }

    /** Searches outward from both endpoints and joins the two shortest-path trees. */
    private static RunResult solveBidirectionalBFS(char[][] maze, int[][] terrainCosts,
                                                   Point start, Point exit) {
        long startTime = System.nanoTime();
        int rows = maze.length;
        int cols = maze[0].length;
        boolean[][] fromStart = new boolean[rows][cols];
        boolean[][] fromExit = new boolean[rows][cols];
        int[][] startParent = createParentGrid(rows, cols);
        int[][] exitParent = createParentGrid(rows, cols);
        boolean[][] recorded = new boolean[rows][cols];
        List<Point> visitedOrder = new ArrayList<Point>();
        Queue<Point> startQueue = new ArrayDeque<Point>();
        Queue<Point> exitQueue = new ArrayDeque<Point>();
        startQueue.add(start);
        exitQueue.add(exit);
        fromStart[start.row][start.col] = true;
        fromExit[exit.row][exit.col] = true;
        Point meeting = null;
        boolean expandStart = true;

        while (!startQueue.isEmpty() && !exitQueue.isEmpty() && meeting == null) {
            Queue<Point> queue = expandStart ? startQueue : exitQueue;
            boolean[][] ownVisited = expandStart ? fromStart : fromExit;
            boolean[][] otherVisited = expandStart ? fromExit : fromStart;
            int[][] ownParent = expandStart ? startParent : exitParent;
            int layerSize = queue.size();

            for (int index = 0; index < layerSize && meeting == null; index++) {
                Point current = queue.remove();
                recordVisited(current, recorded, visitedOrder);
                for (Point next : neighbors(current, rows, cols)) {
                    if (maze[next.row][next.col] == '#' || ownVisited[next.row][next.col]) {
                        continue;
                    }
                    ownVisited[next.row][next.col] = true;
                    ownParent[next.row][next.col] = encode(current.row, current.col, cols);
                    queue.add(next);
                    if (otherVisited[next.row][next.col]) {
                        meeting = next;
                        recordVisited(next, recorded, visitedOrder);
                        break;
                    }
                }
            }
            expandStart = !expandStart;
        }

        List<Point> path = new ArrayList<Point>();
        if (meeting != null) {
            path = reconstructPath(start, meeting, startParent, cols);
            int code = exitParent[meeting.row][meeting.col];
            while (code >= 0) {
                Point point = new Point(code / cols, code % cols);
                path.add(point);
                if (point.row == exit.row && point.col == exit.col) {
                    break;
                }
                code = exitParent[point.row][point.col];
            }
        }
        return createRunResult(startTime, visitedOrder, path, meeting != null, terrainCosts);
    }

    /** Uses a priority queue for Greedy Best-First, Dijkstra, and A* searches. */
    private static RunResult solvePrioritySearch(char[][] maze, int[][] terrainCosts,
                                                 Point start, Point exit, boolean greedy,
                                                 boolean useHeuristic) {
        long startTime = System.nanoTime();
        int rows = maze.length;
        int cols = maze[0].length;
        int[][] bestCost = new int[rows][cols];
        int[][] parent = createParentGrid(rows, cols);
        boolean[][] closed = new boolean[rows][cols];
        for (int[] row : bestCost) {
            Arrays.fill(row, Integer.MAX_VALUE);
        }

        PriorityQueue<SearchNode> frontier = new PriorityQueue<SearchNode>(
                Comparator.comparingInt((SearchNode node) -> node.priority)
                        .thenComparingInt(node -> node.heuristic));
        List<Point> visitedOrder = new ArrayList<Point>();
        bestCost[start.row][start.col] = 0;
        int startHeuristic = manhattanDistance(start, exit);
        int startPriority = greedy || useHeuristic ? startHeuristic : 0;
        frontier.add(new SearchNode(start, 0, startPriority, startHeuristic));
        boolean found = false;

        while (!frontier.isEmpty()) {
            SearchNode node = frontier.remove();
            Point current = node.point;
            if (closed[current.row][current.col]
                    || node.cost != bestCost[current.row][current.col]) {
                continue;
            }
            closed[current.row][current.col] = true;
            visitedOrder.add(current);
            if (current.row == exit.row && current.col == exit.col) {
                found = true;
                break;
            }

            for (Point next : neighbors(current, rows, cols)) {
                if (maze[next.row][next.col] == '#' || closed[next.row][next.col]) {
                    continue;
                }
                int nextCost = node.cost + terrainCosts[next.row][next.col];
                if (nextCost >= bestCost[next.row][next.col]) {
                    continue;
                }
                bestCost[next.row][next.col] = nextCost;
                parent[next.row][next.col] = encode(current.row, current.col, cols);
                int heuristic = manhattanDistance(next, exit);
                int priority = greedy ? heuristic
                        : nextCost + (useHeuristic ? heuristic : 0);
                frontier.add(new SearchNode(next, nextCost, priority, heuristic));
            }
        }

        List<Point> path = found
                ? reconstructPath(start, exit, parent, cols) : new ArrayList<Point>();
        return createRunResult(startTime, visitedOrder, path, found, terrainCosts);
    }

    private static int[][] createParentGrid(int rows, int cols) {
        int[][] parent = new int[rows][cols];
        for (int[] row : parent) {
            Arrays.fill(row, -1);
        }
        return parent;
    }

    private static void recordVisited(Point point, boolean[][] recorded,
                                      List<Point> visitedOrder) {
        if (!recorded[point.row][point.col]) {
            recorded[point.row][point.col] = true;
            visitedOrder.add(point);
        }
    }

    private static int manhattanDistance(Point first, Point second) {
        return Math.abs(first.row - second.row) + Math.abs(first.col - second.col);
    }

    private static RunResult createRunResult(long startTime, List<Point> visitedOrder,
                                             List<Point> path, boolean found,
                                             int[][] terrainCosts) {
        int totalCost = 0;
        for (int index = 1; index < path.size(); index++) {
            Point point = path.get(index);
            totalCost += terrainCosts[point.row][point.col];
        }
        return new RunResult(visitedOrder.size(), System.nanoTime() - startTime, 0,
                visitedOrder, path, found, totalCost);
    }

    /** Returns the in-bounds neighboring cells in up, right, down, left order. */
    private static List<Point> neighbors(Point current, int rows, int cols) {
        List<Point> result = new ArrayList<Point>();
        if (current.row > 0) result.add(new Point(current.row - 1, current.col));
        if (current.col < cols - 1) result.add(new Point(current.row, current.col + 1));
        if (current.row < rows - 1) result.add(new Point(current.row + 1, current.col));
        if (current.col > 0) result.add(new Point(current.row, current.col - 1));
        return result;
    }

    /** Converts a grid row and column into one integer index. */
    private static int encode(int row, int col, int cols) {
        return row * cols + col;
    }

    /** Rebuilds the route from the exit to the start using the recorded parent cells. */
    private static List<Point> reconstructPath(Point start, Point exit, int[][] parent, int cols) {
        // Follow parent links from the exit back to the start, then reverse the result.
        List<Point> reversed = new ArrayList<Point>();
        int row = exit.row;
        int col = exit.col;
        while (row >= 0 && col >= 0) {
            reversed.add(new Point(row, col));
            if (row == start.row && col == start.col) {
                break;
            }
            int code = parent[row][col];
            if (code < 0) {
                reversed.clear();
                break;
            }
            row = code / cols;
            col = code % cols;
        }
        Collections.reverse(reversed);
        return reversed;
    }

    static class Point {
        final int row;
        final int col;

        /** Creates a grid coordinate from its row and column. */
        Point(int row, int col) {
            this.row = row;
            this.col = col;
        }
    }

    static class RunResult {
        final int visitedCount;
        final long executionTimeNanos;
        final long allocatedMemoryBytes;
        final List<Point> visitedOrder;
        final List<Point> path;
        final boolean found;
        final int totalCost;

        /** Stores the search result, including route details and performance measurements. */
        RunResult(int visitedCount, long executionTimeNanos, long allocatedMemoryBytes,
                  List<Point> visitedOrder, List<Point> path, boolean found, int totalCost) {
            this.visitedCount = visitedCount;
            this.executionTimeNanos = executionTimeNanos;
            this.allocatedMemoryBytes = allocatedMemoryBytes;
            this.visitedOrder = visitedOrder;
            this.path = path;
            this.found = found;
            this.totalCost = totalCost;
        }
    }

    static class SearchNode {
        final Point point;
        final int cost;
        final int priority;
        final int heuristic;

        SearchNode(Point point, int cost, int priority, int heuristic) {
            this.point = point;
            this.cost = cost;
            this.priority = priority;
            this.heuristic = heuristic;
        }
    }

    /** Stores a DFS cell and which neighboring cell should be checked next. */
    static class SearchFrame {
        final Point point;
        final List<Point> neighbors;
        int nextNeighbor;

        /** Creates a DFS frame for a cell and its neighboring cells. */
        SearchFrame(Point point, List<Point> neighbors) {
            this.point = point;
            this.neighbors = neighbors;
        }
    }

    static class MazePanel extends JPanel {
        private static final Color FINAL_PATH_COLOR = new Color(255, 210, 79);
        private static final Color OPEN_FLOOR_COLOR = Color.BLACK;

        private char[][] maze;
        private int[][] terrainCosts;
        private Point start;
        private Point exit;
        private Point player;
        private Set<Integer> visited = new HashSet<Integer>();
        private Set<Integer> path = new HashSet<Integer>();

        /** Initializes the panel used to draw the maze grid. */
        MazePanel() {
            setBackground(Color.BLACK);
            setPreferredSize(new Dimension(600, 600));
            setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        }

        /** Replaces the displayed maze and clears or initializes its overlays. */
        void setMaze(char[][] maze, int[][] terrainCosts, Point start, Point exit,
                     Set<Integer> visited, Set<Integer> path) {
            this.maze = maze;
            this.terrainCosts = terrainCosts;
            this.start = start;
            this.exit = exit;
            this.player = start;
            this.visited = visited == null ? new HashSet<Integer>() : visited;
            this.path = path == null ? new HashSet<Integer>() : path;
            repaint();
        }

        /** Returns the current grid position of the player sprite. */
        Point getPlayer() {
            return player;
        }

        /** Updates the player position and redraws the maze. */
        void setPlayer(Point player) {
            this.player = player;
            repaint();
        }

        /** Updates the visited and path overlays and requests a redraw. */
        void setAnimationState(Set<Integer> visited, Set<Integer> path,
                               Point start, Point exit) {
            this.visited = visited;
            this.path = path;
            this.start = start;
            this.exit = exit;
            repaint();
        }

        /** Paints the maze as pixel-like brick tiles and arcade-colored overlays. */
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            if (maze == null) {
                return;
            }

            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            int rows = maze.length;
            int cols = maze[0].length;
            // Fit the whole grid in the panel and center it in the available space.
            int gridSize = Math.min(getWidth(), getHeight());
            int offsetX = (getWidth() - gridSize) / 2;
            int offsetY = (getHeight() - gridSize) / 2;

            for (int row = 0; row < rows; row++) {
                int y = offsetY + row * gridSize / rows;
                int cellBottom = offsetY + (row + 1) * gridSize / rows;
                for (int col = 0; col < cols; col++) {
                    int x = offsetX + col * gridSize / cols;
                    int cellRight = offsetX + (col + 1) * gridSize / cols;
                    int code = row * cols + col;
                    if (maze[row][col] == '#') {
                        paintBrickTile(drawing, x, y, cellRight - x, cellBottom - y);
                    } else if (start != null && row == start.row && col == start.col) {
                        drawing.setColor(new Color(67, 145, 62));
                        drawing.fillRect(x, y, cellRight - x, cellBottom - y);
                    } else if (exit != null && row == exit.row && col == exit.col) {
                        drawing.setColor(new Color(174, 48, 34));
                        drawing.fillRect(x, y, cellRight - x, cellBottom - y);
                    } else if (path.contains(code)) {
                        drawing.setColor(FINAL_PATH_COLOR);
                        drawing.fillRect(x, y, cellRight - x, cellBottom - y);
                    } else if (visited.contains(code)) {
                        drawing.setColor(new Color(65, 153, 183));
                        drawing.fillRect(x, y, cellRight - x, cellBottom - y);
                    } else {
                        drawing.setColor(OPEN_FLOOR_COLOR);
                        drawing.fillRect(x, y, cellRight - x, cellBottom - y);
                    }
                }
            }
            if (player != null) {
                int x = offsetX + player.col * gridSize / cols;
                int y = offsetY + player.row * gridSize / rows;
                int cellWidth = offsetX + (player.col + 1) * gridSize / cols - x;
                int cellHeight = offsetY + (player.row + 1) * gridSize / rows - y;
                int unit = Math.max(1, Math.min(cellWidth, cellHeight) / 6);
                int spriteX = x + (cellWidth - 4 * unit) / 2;
                int spriteY = y + (cellHeight - 5 * unit) / 2;
                drawing.setColor(new Color(71, 39, 20));
                drawing.fillRect(spriteX + unit, spriteY, 3 * unit, unit);
                drawing.setColor(new Color(255, 205, 104));
                drawing.fillRect(spriteX + unit, spriteY + unit, 2 * unit, unit);
                drawing.setColor(new Color(45, 154, 62));
                drawing.fillRect(spriteX, spriteY + 2 * unit, 4 * unit, 2 * unit);
                drawing.setColor(new Color(70, 43, 26));
                drawing.fillRect(spriteX + unit, spriteY + 4 * unit, 3 * unit, unit);
            }
            drawing.dispose();
        }

        /** Draws one wall cell with a shaded, raised-brick appearance. */
        private void paintBrickTile(Graphics2D drawing, int x, int y, int width, int height) {
            drawing.setColor(new Color(77, 46, 28));
            drawing.fillRect(x, y, width, height);
            if (width < 3 || height < 3) {
                drawing.setColor(BRICK_COLOR);
                drawing.fillRect(x, y, width, height);
                return;
            }

            int inset = Math.max(1, Math.min(width, height) / 12);
            int faceX = x + inset;
            int faceY = y + inset;
            int faceWidth = width - 2 * inset;
            int faceHeight = height - 2 * inset;
            drawing.setColor(BRICK_COLOR);
            drawing.fillRect(faceX, faceY, faceWidth, faceHeight);
            drawing.setColor(new Color(224, 164, 105));
            drawing.fillRect(faceX, faceY, faceWidth, Math.max(1, inset));
            drawing.fillRect(faceX, faceY, Math.max(1, inset), faceHeight / 2);
            drawing.setColor(new Color(112, 65, 38));
            drawing.fillRect(faceX, faceY + faceHeight - inset, faceWidth, inset);
            drawing.fillRect(faceX + faceWidth - inset, faceY, inset, faceHeight);
        }
    }

    static class PixelStarPanel extends JPanel {
        private static final String[] STAR = {
            "0001000",
            "0011100",
            "0111110",
            "1111111",
            "0011100",
            "0101010",
            "1000001"
        };

        /** Initializes the transparent panel used to draw the completion star. */
        PixelStarPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(74, 74));
        }

        /** Paints the star from a small bitmap-like character pattern. */
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            int pixel = 8;
            int originX = (getWidth() - STAR[0].length() * pixel) / 2;
            int originY = (getHeight() - STAR.length * pixel) / 2;
            for (int row = 0; row < STAR.length; row++) {
                for (int col = 0; col < STAR[row].length(); col++) {
                    if (STAR[row].charAt(col) == '1') {
                        int x = originX + col * pixel;
                        int y = originY + row * pixel;
                        drawing.setColor(new Color(112, 65, 27));
                        drawing.fillRect(x + 2, y + 2, pixel, pixel);
                        drawing.setColor(new Color(255, 205, 72));
                        drawing.fillRect(x, y, pixel - 1, pixel - 1);
                        drawing.setColor(new Color(255, 239, 157));
                        drawing.fillRect(x, y, pixel - 3, 2);
                    }
                }
            }
            drawing.dispose();
        }
    }

    /** Paints a reusable square panel with a pixel-like border. */
    static class BlockPanel extends JPanel {
        private final Color fillColor;
        private final int fillAlpha;
        private final boolean drawFrame;

        /** Creates a square panel with the specified fill color. */
        BlockPanel(Color fillColor) {
            this(fillColor, 255, true);
        }

        /** Creates a square panel with the specified fill color and opacity. */
        BlockPanel(Color fillColor, int fillAlpha) {
            this(fillColor, fillAlpha, true);
        }

        /** Creates a panel with explicit fill color, opacity, and frame visibility. */
        BlockPanel(Color fillColor, int fillAlpha, boolean drawFrame) {
            this.fillColor = fillColor;
            this.fillAlpha = Math.max(0, Math.min(255, fillAlpha));
            this.drawFrame = drawFrame;
            setOpaque(false);
        }

        /** Draws the panel's flat background and sharp arcade-style frame. */
        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D drawing = (Graphics2D) graphics.create();
            drawing.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_OFF);
            drawing.setComposite(AlphaComposite.SrcOver.derive(fillAlpha / 255.0f));
            drawing.setColor(fillColor);
            drawing.fillRect(0, 0, getWidth(), getHeight());
            drawing.setComposite(AlphaComposite.SrcOver);
            if (drawFrame && getWidth() > 5 && getHeight() > 5) {
                drawing.setColor(new Color(91, 57, 34));
                drawing.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
                drawing.setColor(new Color(190, 133, 73));
                drawing.drawLine(2, 2, getWidth() - 3, 2);
                drawing.drawLine(2, 2, 2, getHeight() - 3);
            }
            drawing.dispose();
            super.paintComponent(graphics);
        }
    }

    static class MazeGenerator {
        private static final Random RANDOM = new Random();

        /** Randomly carves connected corridors with iterative backtracking. */
        static char[][] generate(int size) {
            char[][] maze = new char[size][size];
            for (int row = 0; row < size; row++) {
                for (int col = 0; col < size; col++) {
                    maze[row][col] = '#';
                }
            }

            // Include the last interior row and column so even grids do not get a second wall band.
            List<Integer> roomRows = mazeCoordinates(size);
            List<Integer> roomCols = mazeCoordinates(size);
            boolean[][] carved = new boolean[size][size];
            Stack<Point> stack = new Stack<Point>();
            Point start = new Point(1, 1);
            carved[start.row][start.col] = true;
            maze[start.row][start.col] = '.';
            stack.push(start);

            while (!stack.isEmpty()) {
                Point current = stack.peek();
                int rowIndex = roomRows.indexOf(current.row);
                int colIndex = roomCols.indexOf(current.col);
                List<Point> candidates = new ArrayList<Point>();
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex - 1, colIndex, carved);
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex, colIndex + 1, carved);
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex + 1, colIndex, carved);
                addRoomCandidate(candidates, roomRows, roomCols, rowIndex, colIndex - 1, carved);
                Collections.shuffle(candidates, RANDOM);

                if (candidates.isEmpty()) {
                    stack.pop();
                    continue;
                }

                Point next = candidates.get(0);
                if (Math.abs(current.row - next.row) > 1
                        || Math.abs(current.col - next.col) > 1) {
                    maze[(current.row + next.row) / 2][(current.col + next.col) / 2] = '.';
                }
                maze[next.row][next.col] = '.';
                carved[next.row][next.col] = true;
                stack.push(next);
            }

            // Add a few randomized loops so the maze has multiple route choices.
            addBraidedPassages(maze);

            int finish = size - 2;
            // Give the finish two approaches while preserving the maze's outer wall.
            maze[finish - 1][finish] = '.';
            maze[finish][finish - 1] = '.';
            maze[start.row][start.col] = 'S';
            maze[finish][finish] = 'E';
            return maze;
        }

        /** Assigns higher entry costs to a randomized subset of open maze cells. */
        static int[][] generateTerrainCosts(char[][] maze) {
            int[][] costs = new int[maze.length][maze[0].length];
            List<Point> eligible = new ArrayList<Point>();
            for (int row = 0; row < maze.length; row++) {
                for (int col = 0; col < maze[0].length; col++) {
                    costs[row][col] = 1;
                    if (maze[row][col] != '#' && maze[row][col] != 'S'
                            && maze[row][col] != 'E') {
                        eligible.add(new Point(row, col));
                        double chance = RANDOM.nextDouble();
                        if (chance < 0.06) {
                            costs[row][col] = 7;
                        } else if (chance < 0.24) {
                            costs[row][col] = 3;
                        }
                    }
                }
            }
            if (!eligible.isEmpty()) {
                Point guaranteedTerrain = eligible.get(RANDOM.nextInt(eligible.size()));
                if (costs[guaranteedTerrain.row][guaranteedTerrain.col] == 1) {
                    costs[guaranteedTerrain.row][guaranteedTerrain.col] = 3;
                }
            }
            return costs;
        }

        /** Opens a randomized subset of internal walls between existing corridors. */
        private static void addBraidedPassages(char[][] maze) {
            for (int row = 1; row < maze.length - 1; row++) {
                for (int col = 1; col < maze[0].length - 1; col++) {
                    if (maze[row][col] != '#' || RANDOM.nextDouble() >= 0.12) {
                        continue;
                    }

                    boolean horizontalPassage = maze[row][col - 1] != '#'
                            && maze[row][col + 1] != '#';
                    boolean verticalPassage = maze[row - 1][col] != '#'
                            && maze[row + 1][col] != '#';
                    if (horizontalPassage || verticalPassage) {
                        maze[row][col] = '.';
                    }
                }
            }
        }

        /** Creates odd maze-room coordinates and appends the last interior coordinate when needed. */
        private static List<Integer> mazeCoordinates(int size) {
            List<Integer> coordinates = new ArrayList<Integer>();
            for (int coordinate = 1; coordinate < size - 1; coordinate += 2) {
                coordinates.add(coordinate);
            }
            int lastInterior = size - 2;
            if (coordinates.get(coordinates.size() - 1) != lastInterior) {
                coordinates.add(lastInterior);
            }
            return coordinates;
        }

        /** Adds an unvisited neighboring maze room to the randomized DFS candidates. */
        private static void addRoomCandidate(List<Point> candidates, List<Integer> rows,
                                             List<Integer> cols, int rowIndex, int colIndex,
                                             boolean[][] carved) {
            if (rowIndex >= 0 && rowIndex < rows.size()
                    && colIndex >= 0 && colIndex < cols.size()) {
                int row = rows.get(rowIndex);
                int col = cols.get(colIndex);
                if (!carved[row][col]) {
                    candidates.add(new Point(row, col));
                }
            }
        }
    }

    /** Starts the Swing application on the event-dispatch thread. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            /** Creates and displays the application window. */
            public void run() {
                new Main().setVisible(true);
            }
        });
    }
}
