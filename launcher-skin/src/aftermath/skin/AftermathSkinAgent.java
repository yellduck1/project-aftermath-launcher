package aftermath.skin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Image;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.instrument.Instrumentation;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.LookAndFeel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

/** Additive presentation/audio extension. No class transformation is registered. */
public final class AftermathSkinAgent {
    private static final String TARGET_FRAME = "net.legacylauncher.ui.LegacyLauncherFrame";
    private static final Color BACKGROUND = new Color(0x0d0d0e);
    private static final Color PANEL = new Color(0x1b1c1e);
    private static final Color TEXT = new Color(0xe3e2de);
    private static final Color MUTED = new Color(0x8e8d88);
    private static final Color ACCENT = new Color(0xd9772e);
    private static final Color LINE = new Color(0x34363a);
    private static final int HEADER_HEIGHT = 68;
    private static final String TITLE = "Project Aftermath \u2014 Launcher";
    private static Timer watcher;
    private static Music music;
    private static JFrame mainFrame;
    private static Path root;
    private static AftermathView view;

    private AftermathSkinAgent() { }

    public static void premain(String options, Instrumentation instrumentation) {
        try {
            root = Paths.get(AftermathSkinAgent.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()).toAbsolutePath().getParent().getParent();
            BootstrapSkin.start(root);
            SwingUtilities.invokeLater(new Runnable() {
                public void run() {
                    try {
                        watcher = new Timer(80, event -> discoverFrame());
                        watcher.setInitialDelay(0);
                        watcher.start();
                    } catch (Throwable failure) { report("initialization", failure); }
                }
            });
        } catch (Throwable failure) { report("initialization", failure); }
    }

    private static void discoverFrame() {
        try {
            if (mainFrame == null) {
                for (Window window : Window.getWindows()) {
                    if(window instanceof JFrame)BootstrapSkin.inspect((JFrame)window);
                    if (window instanceof JFrame && window.isDisplayable()
                            && TARGET_FRAME.equals(window.getClass().getName())) {
                        install((JFrame) window);
                        break;
                    }
                }
            } else if (mainFrame.isDisplayable()) {
                if (!TITLE.equals(mainFrame.getTitle())) mainFrame.setTitle(TITLE);
                updateVisibility();
                if (view != null) view.refresh();
            } else {
                shutdown();
            }
        } catch (Throwable failure) {
            report("presentation", failure);
            if (watcher != null) watcher.stop();
        }
    }

    private static void install(final JFrame frame) throws Exception {
        if (frame.getRootPane().getClientProperty("aftermath.skin.header") != null) return;
        applyFlatLaf(frame);
        view = new AftermathView(frame, root);
        music = view.music;
        mainFrame = frame;
        watcher.setDelay(800);
        frame.getRootPane().putClientProperty("aftermath.skin.header", Boolean.TRUE);
        frame.addWindowListener(new WindowAdapter() {
            public void windowClosed(WindowEvent event) { shutdown(); }
            public void windowIconified(WindowEvent event) { updateVisibility(); }
            public void windowDeiconified(WindowEvent event) { updateVisibility(); }
        });
        frame.addComponentListener(new ComponentAdapter() {
            public void componentHidden(ComponentEvent event) { updateVisibility(); }
            public void componentShown(ComponentEvent event) { updateVisibility(); }
        });
        frame.addWindowStateListener(event -> updateVisibility());
        frame.validate(); frame.repaint();
        updateVisibility(); music.start();
    }

    private static JPanel column() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setOpaque(false);
        return panel;
    }

    private static void applyFlatLaf(JFrame frame) {
        try {
            LookAndFeel existing = UIManager.getLookAndFeel();
            if (existing == null || !existing.getClass().getName().startsWith("com.formdev.flatlaf.")) {
                Class<?> type = Class.forName("com.formdev.flatlaf.FlatDarkLaf", true,
                        frame.getClass().getClassLoader());
                UIManager.setLookAndFeel((LookAndFeel) type.getDeclaredConstructor().newInstance());
                UIManager.put("defaultFont", new Font("Consolas", Font.PLAIN, 13));
                UIManager.put("Component.accentColor", ACCENT);
                UIManager.put("Button.background", PANEL);
                UIManager.put("Button.foreground", TEXT);
                UIManager.put("Button.arc", 0);
                UIManager.put("TextComponent.arc", 0);
                UIManager.put("Component.arc", 0);
                SwingUtilities.updateComponentTreeUI(frame);
            }
        } catch (Throwable failure) { report("look and feel", failure); }
    }

    private static JButton button(String text) {
        JButton button = new JButton(text);
        button.setFont(new Font("Segoe UI", Font.BOLD, 10));
        button.setBackground(PANEL);
        button.setForeground(TEXT);
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        button.setFocusPainted(false);
        return button;
    }

    private static String displayName(Path file) {
        return file.getFileName().toString().replaceFirst("(?i)\\.mp3$", "")
                .replaceFirst("_\\d{7,}$", "").replace("_-_", " \u2014 ").replace('_', ' ');
    }

    private static void updateVisibility() {
        if (mainFrame != null && music != null) {
            music.setSuspended(!mainFrame.isShowing()
                    || (mainFrame.getExtendedState() & Frame.ICONIFIED) != 0);
        }
    }

    private static void shutdown() {
        if (watcher != null) watcher.stop();
        if (music != null) music.stop();
    }

    private static void report(String stage, Throwable failure) {
        System.err.println("[AFTERMATH skin] " + stage + ": "
                + failure.getClass().getSimpleName() + ": " + failure.getMessage());
    }

    interface Listener {
        void trackChanged(Path file, String status);
        void stateChanged(boolean paused);
    }

    /** Decodes only the supplied MP3 playlist; does not touch the system mixer. */
    static final class Music extends PlaylistMusic {
        Music(Path directory, Path preferences, Listener listener) throws IOException {
            super(directory, preferences, listener);
        }
    }

    static final class AudioOutput {
        private SourceDataLine line;
        private byte[] bytes = new byte[9216];
        private boolean paused;

        void write(SampleBuffer samples, float gain) throws Exception {
            if (line == null) {
                AudioFormat format = new AudioFormat(samples.getSampleFrequency(), 16,
                        samples.getChannelCount(), true, false);
                line = (SourceDataLine) AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, format));
                line.open(format, 16384);
                line.start();
            }
            int length = samples.getBufferLength();
            if (bytes.length < length * 2) bytes = new byte[length * 2];
            scalePcm(samples.getBuffer(), length, gain, bytes);
            int offset = 0;
            while (offset < length * 2) offset += line.write(bytes, offset, length * 2 - offset);
        }

        void pause() {
            if (line != null && !paused) { line.stop(); paused = true; }
        }

        void resume() {
            if (line != null && paused) { line.start(); paused = false; }
        }

        void finish() { if (line != null) line.drain(); }
        void close() {
            if (line != null) { line.stop(); line.flush(); line.close(); line = null; }
        }
    }

    /** Gain is applied to PCM samples before they reach the audio device. */
    static void scalePcm(short[] source, int length, float gain, byte[] output) {
        float quietGain = Math.max(0.0f, Math.min(0.30f, gain));
        for (int i = 0; i < length; i++) {
            int sample = Math.round(source[i] * quietGain);
            output[i * 2] = (byte) sample;
            output[i * 2 + 1] = (byte) (sample >> 8);
        }
    }
}
