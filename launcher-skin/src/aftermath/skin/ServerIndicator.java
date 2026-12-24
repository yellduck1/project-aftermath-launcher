package aftermath.skin;

import java.awt.Color;
import java.awt.Dimension;
import javax.swing.*;

/** Periodically checks status off the Swing event thread, with one request in flight. */
final class ServerIndicator extends JPanel {
    private final String address;
    private final JLabel state = AftermathView.label("● ПРОВЕРКА…", 17, true, AftermathView.MUTED);
    private final JLabel detail = AftermathView.label("Ожидание ответа сервера", 11, false, AftermathView.MUTED);
    private final Timer timer;
    private boolean checking;

    ServerIndicator(String address) {
        this.address = address;
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(LEFT_ALIGNMENT);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        add(state);
        add(Box.createVerticalStrut(6));
        add(detail);
        timer = new Timer(15000, event -> refresh());
        timer.setInitialDelay(0);
        timer.setCoalesce(true);
    }

    @Override public void addNotify() {
        super.addNotify();
        timer.start();
    }

    @Override public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    private void refresh() {
        if (checking) return;
        checking = true;
        new SwingWorker<ServerStatus, Void>() {
            @Override protected ServerStatus doInBackground() throws Exception {
                return ServerStatus.query(address);
            }

            @Override protected void done() {
                checking = false;
                try {
                    ServerStatus result = get();
                    state.setText("● СЕРВЕР ОНЛАЙН");
                    state.setForeground(new Color(0x91c77d));
                    String players = result.online >= 0 && result.capacity >= 0
                            ? result.online + "/" + result.capacity + " игроков  ·  " : "";
                    detail.setText(players + result.latency + " мс");
                    setToolTipText("Сервер ответил на запрос Minecraft");
                } catch (Exception failure) {
                    state.setText("● СЕРВЕР ОФЛАЙН");
                    state.setForeground(new Color(0xd56c5a));
                    detail.setText("Нет ответа · повтор через 15 с");
                    setToolTipText("Сервер не ответил на запрос Minecraft с этого компьютера");
                }
            }
        }.execute();
    }
}
