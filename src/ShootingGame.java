import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import javax.sound.sampled.*;
import java.io.File;

public class ShootingGame extends JPanel implements ActionListener, KeyListener {

    static final int WIDTH = 400;
    static final int HEIGHT = 600;

    int playerX = 180;
    int playerY = 520;
    int playerSize = 30;

    ArrayList<int[]> bullets = new ArrayList<>();
    ArrayList<int[]> enemies = new ArrayList<>();
    int enemyTimer = 0;

    boolean gameOver = false;
    int score = 0;

    boolean leftKey = false;
    boolean rightKey = false;

    Timer timer;
    Clip bgmClip;
    FloatControl bgmVolumeControl;

    JSlider bgmSlider;
    JSlider seSlider;

    public ShootingGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        setLayout(null);
        addKeyListener(this);

        // BGMスライダー
        bgmSlider = new JSlider(0, 100, 80);
        bgmSlider.setBounds(60, 10, 120, 30);
        bgmSlider.setBackground(Color.BLACK);
        bgmSlider.setForeground(Color.WHITE);
        bgmSlider.setFocusable(false);
        bgmSlider.addChangeListener(e -> updateBGMVolume());
        add(bgmSlider);

        // SEスライダー
        seSlider = new JSlider(0, 100, 80);
        seSlider.setBounds(250, 10, 120, 30);
        seSlider.setBackground(Color.BLACK);
        seSlider.setForeground(Color.WHITE);
        seSlider.setFocusable(false);
        add(seSlider);

        timer = new Timer(16, this);
        timer.start();
        playBGM();
    }

    void playBGM() {
        try {
            File bgmFile = new File("bgm.wav");
            AudioInputStream audio = AudioSystem.getAudioInputStream(bgmFile);
            bgmClip = AudioSystem.getClip();
            bgmClip.open(audio);
            bgmVolumeControl = (FloatControl) bgmClip.getControl(FloatControl.Type.MASTER_GAIN);
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            bgmClip.start();
            updateBGMVolume();
        } catch (Exception e) {
            System.out.println("BGM読み込みエラー: " + e.getMessage());
        }
    }

    void updateBGMVolume() {
        if (bgmVolumeControl != null) {
            int val = bgmSlider.getValue();
            float dB = val == 0 ? -80f : (float)(Math.log10(val / 100.0) * 20);
            dB = Math.max(bgmVolumeControl.getMinimum(), Math.min(dB, bgmVolumeControl.getMaximum()));
            bgmVolumeControl.setValue(dB);
        }
    }

    float getSEVolume() {
        int val = seSlider.getValue();
        if (val == 0) return -80f;
        return (float)(Math.log10(val / 100.0) * 20);
    }

    void playHitSound() {
        try {
            File hitFile = new File("hit.wav");
            AudioInputStream audio = AudioSystem.getAudioInputStream(hitFile);
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            FloatControl seVolume = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float dB = getSEVolume();
            dB = Math.max(seVolume.getMinimum(), Math.min(dB, seVolume.getMaximum()));
            seVolume.setValue(dB);
            clip.start();
        } catch (Exception e) {
            System.out.println("効果音エラー: " + e.getMessage());
        }
    }

    void resetGame() {
        playerX = 180;
        playerY = 520;
        bullets.clear();
        enemies.clear();
        enemyTimer = 0;
        score = 0;
        gameOver = false;
        if (bgmClip != null) {
            bgmClip.stop();
            bgmClip.setFramePosition(0);
            bgmClip.loop(Clip.LOOP_CONTINUOUSLY);
            bgmClip.start();
        }
        timer.start();
        repaint();
    }

    public void actionPerformed(ActionEvent e) {
        if (gameOver) return;

        if (leftKey && playerX > 0) playerX -= 5;
        if (rightKey && playerX < WIDTH - playerSize) playerX += 5;

        for (int i = bullets.size() - 1; i >= 0; i--) {
            bullets.get(i)[1] -= 10;
            if (bullets.get(i)[1] < 0) bullets.remove(i);
        }

        enemyTimer++;
        if (enemyTimer >= 60) {
            int ex = (int)(Math.random() * (WIDTH - 30));
            enemies.add(new int[]{ex, 0});
            enemyTimer = 0;
        }

        int enemySpeed = 3 + score / 5;

        for (int i = enemies.size() - 1; i >= 0; i--) {
            enemies.get(i)[1] += enemySpeed;
            if (enemies.get(i)[1] > HEIGHT) enemies.remove(i);
        }

        for (int i = bullets.size() - 1; i >= 0; i--) {
            for (int j = enemies.size() - 1; j >= 0; j--) {
                int[] b = bullets.get(i);
                int[] en = enemies.get(j);
                if (b[0] >= en[0] && b[0] <= en[0] + 30 &&
                    b[1] >= en[1] && b[1] <= en[1] + 30) {
                    bullets.remove(i);
                    enemies.remove(j);
                    score++;
                    playHitSound();
                    break;
                }
            }
        }

        for (int[] en : enemies) {
            if (playerX < en[0] + 30 && playerX + playerSize > en[0] &&
                playerY < en[1] + 30 && playerY + playerSize > en[1]) {
                gameOver = true;
                timer.stop();
            }
        }

        repaint();
    }

    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (gameOver) {
            g.setColor(Color.RED);
            g.setFont(new Font("Arial", Font.BOLD, 40));
            g.drawString("GAME OVER", 90, 250);
            g.setColor(Color.WHITE);
            g.setFont(new Font("Arial", Font.PLAIN, 20));
            g.drawString("Score: " + score, 170, 300);

            g.setColor(Color.GREEN);
            g.fillRoundRect(130, 340, 140, 50, 20, 20);
            g.setColor(Color.BLACK);
            g.setFont(new Font("Arial", Font.BOLD, 20));
            g.drawString("RETRY", 168, 372);
            return;
        }

        // 自機
        g.setColor(Color.CYAN);
        g.fillPolygon(
            new int[]{playerX + playerSize / 2, playerX, playerX + playerSize},
            new int[]{playerY, playerY + playerSize, playerY + playerSize},
            3
        );

        // 弾
        g.setColor(Color.YELLOW);
        for (int[] b : bullets) {
            g.fillRect(b[0], b[1], 5, 10);
        }

        // 敵
        g.setColor(Color.RED);
        for (int[] en : enemies) {
            g.fillRect(en[0], en[1], 30, 30);
        }

        // スコア・スピード
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.PLAIN, 20));
        g.drawString("Score: " + score, 10, 25);
        g.drawString("Speed: " + (3 + score / 5), 10, 50);

        // スライダーラベル
        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.drawString("BGM", 75, 48);
        g.drawString("SE", 268, 48);
    }

    public void keyPressed(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_LEFT) leftKey = true;
        if (e.getKeyCode() == KeyEvent.VK_RIGHT) rightKey = true;
        if (e.getKeyCode() == KeyEvent.VK_SPACE && !gameOver) {
            bullets.add(new int[]{playerX + playerSize / 2, playerY});
        }
        if (e.getKeyCode() == KeyEvent.VK_R && gameOver) {
            resetGame();
        }
    }

    public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_LEFT) leftKey = false;
        if (e.getKeyCode() == KeyEvent.VK_RIGHT) rightKey = false;
    }

    public void keyTyped(KeyEvent e) {}

    public static void main(String[] args) {
        JFrame frame = new JFrame("シューティングゲーム");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        ShootingGame game = new ShootingGame();
        frame.add(game);
        frame.pack();
        frame.setVisible(true);
    }
}