package nokiasnake;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.prefs.Preferences;
import javax.swing.JPanel;
import javax.swing.Timer;

public class SnakePanel extends JPanel implements ActionListener {
    private static final int TILE = 20;
    private static final int COLS = 24;
    private static final int ROWS = 18;
    private static final int HUD_HEIGHT = 40;

    private static final int[] SPEED_DELAYS = {165, 125, 92, 68};
    private static final String PREF_BEST = "nokia_snake_best_score";
    private static final String PREF_THEME = "nokia_snake_theme_idx";

    private record Theme(
        String name,
        Color bg,
        Color hudBg,
        Color grid,
        Color border,
        Color head,
        Color body,
        Color food,
        Color overlay
    ) {}

    private static final Theme[] THEMES = {
        new Theme(
            "OLIVE",
            new Color(0x9B, 0xBC, 0x0F),
            new Color(0x8A, 0xA8, 0x0D),
            new Color(15, 56, 15, 28),
            new Color(0x0F, 0x38, 0x0F),
            new Color(0x0F, 0x38, 0x0F),
            new Color(0x30, 0x62, 0x30),
            new Color(0x0F, 0x38, 0x0F),
            new Color(155, 188, 15, 232)
        ),
        new Theme(
            "NEON",
            new Color(0x0B, 0x10, 0x1B),
            new Color(0x11, 0x18, 0x27),
            new Color(56, 189, 248, 22),
            new Color(0x38, 0xBD, 0xF8),
            new Color(0x34, 0xD3, 0x99),
            new Color(0x05, 0x96, 0x69),
            new Color(0xFB, 0x71, 0x85),
            new Color(11, 16, 27, 232)
        ),
        new Theme(
            "AMBER",
            new Color(0x23, 0x19, 0x11),
            new Color(0x1A, 0x12, 0x0C),
            new Color(251, 191, 36, 24),
            new Color(0xF5, 0x9E, 0x0B),
            new Color(0xFE, 0xF3, 0xC7),
            new Color(0xD9, 0x77, 0x06),
            new Color(0x38, 0xBD, 0xF8),
            new Color(35, 25, 17, 232)
        ),
        new Theme(
            "ICE",
            new Color(0xE2, 0xE8, 0xF0),
            new Color(0xCB, 0xD5, 0xE1),
            new Color(30, 41, 59, 24),
            new Color(0x1E, 0x29, 0x3B),
            new Color(0x0F, 0x17, 0x2A),
            new Color(0x02, 0x84, 0xC7),
            new Color(0xDC, 0x26, 0x26),
            new Color(226, 232, 240, 232)
        )
    };

    private record Particle(double x, double y, double vx, double vy, int life) {}

    private enum State { IDLE, PLAYING, PAUSED, GAMEOVER }

    private final List<Point> snake = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final Deque<Point> inputQueue = new ArrayDeque<>();
    private final Random random = new Random();
    private final Preferences prefs = Preferences.userNodeForPackage(SnakePanel.class);

    private Point direction = new Point(1, 0);
    private Point food = new Point(12, 9);

    private State state = State.IDLE;
    private int score = 0;
    private int bestScore = 0;
    private int speedIndex = 0;
    private int themeIndex = 0;
    private int pulseTick = 0;
    private boolean soundEnabled = true;

    private Timer timer;

    public SnakePanel() {
        setPreferredSize(new Dimension(COLS * TILE, ROWS * TILE + HUD_HEIGHT));
        setFocusable(true);

        bestScore = prefs.getInt(PREF_BEST, 0);
        themeIndex = Math.floorMod(prefs.getInt(PREF_THEME, 0), THEMES.length);
        resetSnake();

        timer = new Timer(SPEED_DELAYS[speedIndex], this);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyPress(e.getKeyCode());
            }
        });
    }

    private Theme currentTheme() {
        return THEMES[themeIndex];
    }

    private void resetSnake() {
        snake.clear();
        particles.clear();
        snake.add(new Point(7, 9));
        snake.add(new Point(6, 9));
        snake.add(new Point(5, 9));
        direction = new Point(1, 0);
        inputQueue.clear();
        score = 0;
        spawnFood();
    }

    private void startGame() {
        resetSnake();
        state = State.PLAYING;
        timer.setDelay(SPEED_DELAYS[speedIndex]);
        timer.start();
        beep();
        repaint();
    }

    private void togglePause() {
        if (state == State.PLAYING) {
            state = State.PAUSED;
            timer.stop();
            repaint();
        } else if (state == State.PAUSED) {
            state = State.PLAYING;
            timer.start();
            repaint();
        }
    }

    private void gameOver() {
        state = State.GAMEOVER;
        timer.stop();
        beep();
        if (score > bestScore) {
            bestScore = score;
            prefs.putInt(PREF_BEST, bestScore);
        }
        repaint();
    }

    private void beep() {
        if (soundEnabled) {
            Toolkit.getDefaultToolkit().beep();
        }
    }

    private void spawnFood() {
        List<Point> freeCells = new ArrayList<>();
        for (int y = 0; y < ROWS; y++) {
            for (int x = 0; x < COLS; x++) {
                Point p = new Point(x, y);
                if (!snake.contains(p)) {
                    freeCells.add(p);
                }
            }
        }
        if (!freeCells.isEmpty()) {
            food = freeCells.get(random.nextInt(freeCells.size()));
        }
    }

    private void spawnParticles(int cellX, int cellY) {
        double cx = cellX * TILE + TILE / 2.0;
        double cy = HUD_HEIGHT + cellY * TILE + TILE / 2.0;
        for (int i = 0; i < 10; i++) {
            double angle = (Math.PI * 2 * i) / 10 + random.nextDouble() * 0.3;
            double speed = 1.2 + random.nextDouble() * 2.2;
            particles.add(new Particle(cx, cy, Math.cos(angle) * speed, Math.sin(angle) * speed, 12));
        }
    }

    private void updateParticles() {
        Iterator<Particle> it = particles.iterator();
        List<Particle> updated = new ArrayList<>();
        while (it.hasNext()) {
            Particle p = it.next();
            if (p.life > 1) {
                updated.add(new Particle(p.x + p.vx, p.y + p.vy, p.vx * 0.9, p.vy * 0.9, p.life - 1));
            }
        }
        particles.clear();
        particles.addAll(updated);
    }

    private void queueDirection(Point candidate) {
        Point last = inputQueue.isEmpty() ? direction : inputQueue.peekLast();
        boolean opposite = last.x + candidate.x == 0 && last.y + candidate.y == 0;
        boolean same = last.x == candidate.x && last.y == candidate.y;
        if (!opposite && !same && inputQueue.size() < 2) {
            inputQueue.addLast(candidate);
        }
    }

    private void handleKeyPress(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_UP, KeyEvent.VK_W -> {
                ensureStarted();
                queueDirection(new Point(0, -1));
            }
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> {
                ensureStarted();
                queueDirection(new Point(0, 1));
            }
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> {
                ensureStarted();
                queueDirection(new Point(-1, 0));
            }
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> {
                ensureStarted();
                queueDirection(new Point(1, 0));
            }
            case KeyEvent.VK_SPACE, KeyEvent.VK_P -> {
                if (state == State.IDLE || state == State.GAMEOVER) {
                    startGame();
                } else {
                    togglePause();
                }
            }
            case KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4 -> {
                speedIndex = keyCode - KeyEvent.VK_1;
                timer.setDelay(SPEED_DELAYS[speedIndex]);
                repaint();
            }
            case KeyEvent.VK_C -> {
                themeIndex = (themeIndex + 1) % THEMES.length;
                prefs.putInt(PREF_THEME, themeIndex);
                repaint();
            }
            case KeyEvent.VK_M -> {
                soundEnabled = !soundEnabled;
                repaint();
            }
            case KeyEvent.VK_R -> startGame();
            default -> { }
        }
    }

    private void ensureStarted() {
        if (state == State.IDLE || state == State.GAMEOVER) {
            startGame();
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        pulseTick++;
        updateParticles();

        if (state != State.PLAYING) {
            repaint();
            return;
        }

        if (!inputQueue.isEmpty()) {
            direction = inputQueue.pollFirst();
        }

        Point head = snake.get(0);
        Point nextHead = new Point(head.x + direction.x, head.y + direction.y);

        if (nextHead.x < 0 || nextHead.x >= COLS || nextHead.y < 0 || nextHead.y >= ROWS) {
            gameOver();
            return;
        }

        boolean willEat = nextHead.equals(food);
        int limit = willEat ? snake.size() : snake.size() - 1;
        for (int i = 0; i < limit; i++) {
            if (snake.get(i).equals(nextHead)) {
                gameOver();
                return;
            }
        }

        snake.add(0, nextHead);
        if (willEat) {
            score += 10 * (speedIndex + 1);
            if (score > bestScore) {
                bestScore = score;
                prefs.putInt(PREF_BEST, bestScore);
            }
            spawnParticles(food.x, food.y);
            beep();
            spawnFood();
        } else {
            snake.remove(snake.size() - 1);
        }

        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Theme theme = currentTheme();

        // Board background
        g2.setColor(theme.bg);
        g2.fillRect(0, HUD_HEIGHT, COLS * TILE, ROWS * TILE);

        // HUD bar
        g2.setColor(theme.hudBg);
        g2.fillRect(0, 0, getWidth(), HUD_HEIGHT);
        g2.setColor(theme.border);
        g2.setStroke(new BasicStroke(2f));
        g2.drawLine(0, HUD_HEIGHT - 1, getWidth(), HUD_HEIGHT - 1);

        g2.setFont(new Font("Monospaced", Font.BOLD, 12));
        g2.drawString(String.format("SCR:%03d", score), 10, 25);
        g2.drawString(String.format("%s S%d %s", theme.name, speedIndex + 1, soundEnabled ? "SND" : "MUTE"), 128, 25);
        g2.drawString(String.format("BST:%03d", bestScore), getWidth() - 96, 25);

        // Subtle grid
        g2.setColor(theme.grid);
        g2.setStroke(new BasicStroke(1f));
        for (int x = 0; x <= COLS; x++) {
            int px = x * TILE;
            g2.drawLine(px, HUD_HEIGHT, px, HUD_HEIGHT + ROWS * TILE);
        }
        for (int y = 0; y <= ROWS; y++) {
            int py = HUD_HEIGHT + y * TILE;
            g2.drawLine(0, py, COLS * TILE, py);
        }

        // Playfield border
        g2.setColor(theme.border);
        g2.setStroke(new BasicStroke(2f));
        g2.drawRect(1, HUD_HEIGHT + 1, COLS * TILE - 2, ROWS * TILE - 2);

        // Pulsing food
        int pulse = (int) Math.round(Math.sin(pulseTick * 0.45) * 1.5);
        int foodSize = TILE - 6 + pulse;
        int fx = food.x * TILE + (TILE - foodSize) / 2;
        int fy = HUD_HEIGHT + food.y * TILE + (TILE - foodSize) / 2;
        g2.setColor(theme.food);
        g2.fillRoundRect(fx, fy, foodSize, foodSize, 6, 6);

        // Snake segments
        for (int i = snake.size() - 1; i >= 0; i--) {
            Point seg = snake.get(i);
            boolean isHead = (i == 0);
            g2.setColor(isHead ? theme.head : theme.body);
            int inset = isHead ? 1 : 2;
            g2.fillRoundRect(
                seg.x * TILE + inset,
                HUD_HEIGHT + seg.y * TILE + inset,
                TILE - inset * 2,
                TILE - inset * 2,
                isHead ? 7 : 5,
                isHead ? 7 : 5
            );
        }

        // Particles
        for (Particle p : particles) {
            int alpha = Math.max(0, Math.min(255, p.life * 20));
            Color fc = theme.food;
            g2.setColor(new Color(fc.getRed(), fc.getGreen(), fc.getBlue(), alpha));
            g2.fillOval((int) p.x - 3, (int) p.y - 3, 6, 6);
        }

        // Overlay card
        if (state != State.PLAYING) {
            int boxW = getWidth() - 84;
            int boxH = 152;
            int boxX = 42;
            int boxY = HUD_HEIGHT + (ROWS * TILE - boxH) / 2;

            g2.setColor(theme.overlay);
            g2.fillRoundRect(boxX, boxY, boxW, boxH, 14, 14);

            g2.setColor(theme.border);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(boxX, boxY, boxW, boxH, 14, 14);

            String title = switch (state) {
                case IDLE -> "NOKIA SNAKE";
                case PAUSED -> "PAUSED";
                case GAMEOVER -> "GAME OVER";
                case PLAYING -> "";
            };
            String line1 = (state == State.GAMEOVER)
                ? "SCORE: " + score + "   BEST: " + bestScore
                : "Arrows / WASD • Space: Pause";
            String line2 = "C: Theme • 1-4: Speed • M: Mute";

            drawCentered(g2, title, new Font("Monospaced", Font.BOLD, 22), boxY + 46);
            drawCentered(g2, line1, new Font("Monospaced", Font.BOLD, 12), boxY + 86);
            drawCentered(g2, line2, new Font("Monospaced", Font.PLAIN, 11), boxY + 118);
        }
    }

    private void drawCentered(Graphics2D g2, String text, Font font, int y) {
        g2.setFont(font);
        FontMetrics fm = g2.getFontMetrics();
        int x = (getWidth() - fm.stringWidth(text)) / 2;
        g2.drawString(text, x, y);
    }
}