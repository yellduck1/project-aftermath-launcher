package aftermath.skin;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.lang.reflect.*;
import java.net.URI;
import java.nio.file.*;
import java.util.Properties;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.Border;

/** Presentation adapter over the existing Legacy controls and their listeners. */
final class AftermathView {
    static final Color BG = new Color(0x101112), CARD = new Color(0x111313);
    static final Color FG = new Color(0xe8e3d9), MUTED = new Color(0x99938a);
    static final Color ORANGE = new Color(0xce7a2e), LINE = new Color(0x69421f);
    final JFrame frame;
    final Path root;
    final Object mainPane, defaultScene, loginForm;
    final JComboBox<Object> nativeAccounts, nativeVersions;
    final AbstractButton nativePlay;
    final JCheckBox nativeForce;
    final Container original;
    final CardLayout cards = new CardLayout();
    final JPanel views = new JPanel(cards);
    final JPanel nativeHost = new JPanel(new BorderLayout());
    final JLabel profileState = label("Не подключён", 19, true, FG);
    final ReadinessBadge status = new ReadinessBadge();
    final JLabel nativeTitle = label("Legacy Launcher", 16, true, FG);
    final JButton play = button("ЗАПУСТИТЬ", 12);
    final JButton connect = button("ПОДКЛЮЧИТЬСЯ К СЕРВЕРУ", 19);
    final JLabel track = label("Музыка", 11, false, MUTED);
    final JButton pause = button("Ⅱ", 13), next = button("»", 14);
    final Properties community = new Properties();
    final JProgressBar progress = new JProgressBar();
    final AftermathSkinAgent.Music music;
    UpdateController updates;
    String nativeMode = null;
    boolean mirroring;

    @SuppressWarnings("unchecked")
    AftermathView(JFrame frame, Path root) throws Exception {
        this.frame = frame;
        this.root = root;
        original = frame.getContentPane();
        mainPane = field(frame, "mp");
        defaultScene = field(mainPane, "defaultScene");
        loginForm = field(defaultScene, "loginForm");
        nativeAccounts = (JComboBox<Object>) field(loginForm, "accounts");
        nativeVersions = (JComboBox<Object>) field(loginForm, "versions");
        Object buttons = field(loginForm, "buttons");
        nativePlay = (AbstractButton) privateField(field(buttons, "play"), "button");
        nativeForce = (JCheckBox) field(field(loginForm, "checkbox"), "forceupdate");
        try (InputStream input = Files.newInputStream(root.resolve("skin/community.properties"))) {
            community.load(input);
        } catch (IOException ignored) { }
        music = new AftermathSkinAgent.Music(root.resolve("music"), root.resolve("skin/music.properties"),
            new AftermathSkinAgent.Listener() {
                public void trackChanged(final Path path, final String message) {
                    SwingUtilities.invokeLater(() -> {
                        track.setText(path == null ? message : trackName(path));
                        track.setToolTipText(path == null ? message : path.getFileName().toString());
                    });
                }
                public void stateChanged(final boolean paused) {
                    SwingUtilities.invokeLater(() -> {
                        pause.setText(paused ? "▶" : "Ⅱ");
                        pause.setToolTipText(paused ? "Включить музыку" : "Пауза");
                    });
                }
            });
        JPanel nativeBar = transparent(new BorderLayout(16, 0));
        nativeBar.setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));
        JButton back = button("← Назад", 12);
        back.addActionListener(e -> home());
        nativeBar.add(back, BorderLayout.WEST);
        nativeBar.add(nativeTitle, BorderLayout.CENTER);
        nativeHost.setBackground(BG);
        nativeHost.add(nativeBar, BorderLayout.NORTH);
        nativeHost.add(original, BorderLayout.CENTER);
        views.add(buildHome(), "home");
        views.add(nativeHost, "native");
        frame.setContentPane(views);
        frame.setMinimumSize(new Dimension(1080, 740));
        frame.setSize(1160, 780);
        frame.setLocationRelativeTo(null);
        frame.setTitle("Project Aftermath — Launcher");
        try { frame.setIconImage(ImageIO.read(root.resolve("skin/icon.png").toFile())); }
        catch (IOException ignored) { }
        home();
        frame.validate();
        refresh();
    }

    private JPanel buildHome() throws Exception {
        Backdrop home = new Backdrop(root.resolve("skin/background.jpg"));
        home.setLayout(new BorderLayout(26, 20));
        home.setBorder(BorderFactory.createEmptyBorder(24, 30, 22, 30));

        JPanel header = transparent(new BorderLayout(20, 0));
        JPanel brand = transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
        Image icon = ImageIO.read(root.resolve("skin/icon.png").toFile());
        brand.add(new JLabel(new ImageIcon(icon.getScaledInstance(50, 50, Image.SCALE_SMOOTH))));
        brand.add(Box.createHorizontalStrut(14));
        JLabel wordmark = label("PROJECT AFTERMATH", 20, true, FG);
        wordmark.setFont(wordmark.getFont().deriveFont(java.util.Collections.singletonMap(
                java.awt.font.TextAttribute.TRACKING, Float.valueOf(0.09f))));
        brand.add(wordmark);
        header.add(brand, BorderLayout.WEST);
        JPanel nav = row(10);
        JButton discord = linkButton(communityCaption("Discord", "discord.project.url"));
        discord.addActionListener(e -> openCommunity("discord.project.url"));
        JButton mods = linkButton("Моды");
        mods.addActionListener(e -> openFolder(root.resolve("game/mods")));
        JButton settings = button("Настройки", 12);
        settings.addActionListener(e -> showSettings());
        nav.add(discord); nav.add(mods); nav.add(settings);
        header.add(nav, BorderLayout.EAST);
        home.add(header, BorderLayout.NORTH);

        JPanel body = transparent(new GridBagLayout());
        JPanel left = column();
        gap(left, 12);
        left.add(new HeroTitle(root));
        gap(left, 16);
        left.add(status);
        gap(left, 12);
        connect.setFont(font(18, true));
        connect.putClientProperty("project.primary", Boolean.TRUE);
        connect.setHorizontalAlignment(SwingConstants.LEFT);
        connect.setBackground(ORANGE);
        connect.setForeground(new Color(0x171a1b));
        connect.setBorder(BorderFactory.createEmptyBorder(15, 22, 15, 22));
        connect.setPreferredSize(new Dimension(580, 56));
        connect.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        connect.setToolTipText("Запустить выбранную сборку и подключиться к " + serverAddress());
        connect.setEnabled(false);
        connect.addActionListener(e -> connectToServer());
        play.addActionListener(e -> {
            try { ClientPresentationSetup.prepare(root); nativePlay.doClick(); }
            catch(IOException failure) { error(failure); }
        });
        left.add(connect);
        gap(left, 10);
        updates = new UpdateController(frame, root);
        JPanel actions = transparent(new GridLayout(1, 2, 12, 0));
        actions.setPreferredSize(new Dimension(560, 46));
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        play.setFont(font(14, true));
        play.setToolTipText("Запустить игру без мгновенного подключения к серверу");
        actions.add(play);
        actions.add(updates.button);
        left.add(actions);
        gap(left, 15);
        JCheckBox force = new JCheckBox("Принудительно обновить файлы игры при запуске");
        force.setModel(nativeForce.getModel());
        TerminalControls.CheckIcon checkIcon = new TerminalControls.CheckIcon();
        force.setIcon(checkIcon); force.setSelectedIcon(checkIcon);
        force.setOpaque(false);
        force.setForeground(MUTED);
        force.setFont(font(11, false));
        force.setToolTipText("Переустановить файлы выбранной версии Minecraft средствами Legacy Launcher");
        force.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(force);
        gap(left, 16);
        progress.setMaximumSize(new Dimension(Integer.MAX_VALUE, 4));
        progress.setPreferredSize(new Dimension(400, 4));
        progress.setForeground(ORANGE);
        progress.setBackground(LINE);
        progress.setBorderPainted(false);
        progress.setVisible(false);
        left.add(progress);
        left.add(Box.createVerticalGlue());

        JPanel right = column();
        right.setPreferredSize(new Dimension(330, 400));
        JPanel server = new Surface(16);
        server.add(cap("СЕРВЕР")); gap(server, 9);
        server.add(new ServerIndicator(serverAddress())); gap(server, 3);
        server.add(label(serverAddress(), 11, false, MUTED));
        right.add(server); gap(right, 12);
        JPanel profile = new Surface(16);
        profile.add(cap("ПРОФИЛЬ")); gap(profile, 8);
        profileState.setFont(font(18, true));
        profile.add(profileState); gap(profile, 10);
        profile.add(mirrorCombo(nativeAccounts)); gap(profile, 8);
        JButton account = button("Управление аккаунтами", 12);
        stretch(account, 36);
        account.addActionListener(e -> nativeAction("Профиль", "accounts", "openAccountEditor"));
        profile.add(account);
        right.add(profile); gap(right,12);
        JPanel pack = new Surface(16);
        pack.add(cap("УСТАНОВЛЕННАЯ СБОРКА")); gap(pack,8);
        pack.add(label(packCaption(),17,true,FG)); gap(pack,6);
        pack.add(label("CORE " + modVersion("core") + "  ·  FACTIONS " + modVersion("factions"), 11, false, MUTED));
        gap(pack, 4);
        pack.add(label("GEAR " + modVersion("gear") + " · VEHICLES " + modVersion("vehicles"), 11, false, MUTED));
        gap(pack, 4);
        pack.add(label("VOICE " + modVersion("voice"), 11, false, MUTED));
        gap(pack, 10);
        pack.add(mirrorCombo(nativeVersions));
        right.add(pack); right.add(Box.createVerticalGlue());

        GridBagConstraints c = new GridBagConstraints();
        c.gridx=0; c.gridy=0; c.weightx=1; c.weighty=1;
        c.fill=GridBagConstraints.BOTH; c.insets=new Insets(0,0,0,30);
        body.add(left,c);
        c.gridx=1; c.weightx=0; c.insets=new Insets(0,0,0,0);
        body.add(right,c);
        home.add(body, BorderLayout.CENTER);

        JPanel footer = transparent(new BorderLayout(28, 0));
        JPanel footerLeft = column();
        footerLeft.add(Box.createVerticalGlue());
        JPanel files = row(8);
        JButton game = linkButton("Папка игры");
        game.addActionListener(e -> openFolder(root.resolve("game")));
        JButton logs = linkButton("Журнал");
        logs.addActionListener(e -> openFolder(root.resolve("game/logs")));
        JButton versions = linkButton("Версии игры");
        versions.addActionListener(e -> nativeAction("Версии игры", "versions", "openVersionManager"));
        JButton servers = linkButton("Серверы Legacy");
        servers.setToolTipText("Список серверов и рекламные предложения Legacy Launcher");
        servers.addActionListener(e -> showServers());
        files.add(game); files.add(logs); files.add(versions); files.add(servers);
        footerLeft.add(files); gap(footerLeft, 9);
        JButton credits = linkButton("На основе Legacy Launcher 170.2");
        credits.setFont(font(10, false));
        credits.putClientProperty("project.caption", Boolean.TRUE);
        credits.setForeground(new Color(0x78838a));
        credits.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
        credits.addActionListener(e -> about());
        footerLeft.add(credits);
        footer.add(footerLeft, BorderLayout.WEST);
        footer.add(musicCard(), BorderLayout.EAST);
        home.add(footer, BorderLayout.SOUTH);
        return home;
    }

    private JPanel musicCard() {
        return new MusicPanel(music);
    }

    private String packCaption() {
        int count = 0;
        try (DirectoryStream<Path> mods = Files.newDirectoryStream(root.resolve("game/mods"), "*.jar")) {
            for (Path mod : mods) if (Files.isRegularFile(mod)) count++;
        } catch (IOException ignored) { }
        int last = count % 10, tens = count % 100;
        String word = tens >= 11 && tens <= 14 ? "модов" : last == 1 ? "мод" : last >= 2 && last <= 4 ? "мода" : "модов";
        return count + " " + word + "  ·  1.20.1";
    }

    private String modVersion(String module) {
        String prefix = "aftermath_" + module + "-";
        try (DirectoryStream<Path> files = Files.newDirectoryStream(root.resolve("game/mods"), prefix + "*.jar")) {
            for (Path file : files) {
                if (!Files.isRegularFile(file)) continue;
                String name = file.getFileName().toString();
                return name.substring(prefix.length(), name.length() - 4);
            }
        } catch (IOException ignored) { }
        return "—";
    }

    private static JButton linkButton(String text) {
        JButton b = button(text, 12);
        b.setContentAreaFilled(false);
        b.putClientProperty("project.link", Boolean.TRUE);
        b.setBorder(BorderFactory.createEmptyBorder(7, 12, 7, 12));
        b.setForeground(MUTED);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setForeground(FG); }
            public void mouseExited(MouseEvent e) { b.setForeground(MUTED); }
        });
        return b;
    }

    private static JComponent hairline() {
        JPanel line = new JPanel();
        line.setBackground(LINE);
        line.setAlignmentX(Component.LEFT_ALIGNMENT);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(260, 1));
        return line;
    }

    private static final class Surface extends JPanel {
        Surface(int padding) {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setOpaque(false);
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setBorder(BorderFactory.createEmptyBorder(padding,padding,padding,padding));
        }
        @Override public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
        protected void paintComponent(Graphics g) {
            Graphics2D gg = (Graphics2D) g.create();
            gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            TerminalControls.frame(gg, getWidth(), getHeight());
            gg.dispose();
            super.paintComponent(g);
        }
    }


    @SuppressWarnings({"unchecked", "rawtypes"})
    private JComboBox<Object> mirrorCombo(final JComboBox<Object> source) {
        JComboBox<Object> combo = new JComboBox<Object>(source.getModel());
        ListCellRenderer<? super Object> nativeRenderer = source.getRenderer();
        combo.setRenderer((list, value, index, selected, focused) -> {
            Component cell = nativeRenderer.getListCellRendererComponent(list, value, index, selected, focused);
            cell.setFont(font(12, false));
            cell.setForeground(FG);
            cell.setBackground(selected ? new Color(0x372314) : TerminalControls.INK);
            return cell;
        });
        combo.setUI(new TerminalControls.ComboUI());
        combo.setBorder(BorderFactory.createMatteBorder(1, 2, 1, 1, TerminalControls.EDGE));
        combo.setFont(font(12,false));
        combo.setAlignmentX(Component.LEFT_ALIGNMENT);
        combo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        combo.setPreferredSize(new Dimension(290,34)); combo.setBackground(TerminalControls.INK); combo.setForeground(FG);
        source.addPropertyChangeListener("model", e -> combo.setModel(source.getModel()));
        source.addPropertyChangeListener("enabled", e -> combo.setEnabled(source.isEnabled()));
        combo.setEnabled(source.isEnabled());
        return combo;
    }

    void refresh() {
        try {
            String text=nativePlay.getText();
            play.setText(text==null || text.trim().isEmpty() || "запустить".equalsIgnoreCase(text.trim()) ? "ЗАПУСТИТЬ ИГРУ" : text.toUpperCase(java.util.Locale.ROOT));
            play.setEnabled(nativePlay.isEnabled());
            Object account=call(nativeAccounts,"getAccount");
            profileState.setText(account==null ? "Не подключён" : "Профиль выбран");
            boolean busy = false;
            String activity = "";
            Object delayed=field(mainPane,"progress");
            if ((Boolean)call(delayed,"isLoaded")) {
                Object nativeProgress=call(delayed,"get");
                if(nativeProgress instanceof JProgressBar) {
                    JProgressBar bar=(JProgressBar)nativeProgress;
                    progress.setModel(bar.getModel()); progress.setIndeterminate(bar.isIndeterminate());
                    progress.setVisible(bar.isVisible());
                    String middle=String.valueOf(privateField(nativeProgress,"cS"));
                    String west=String.valueOf(privateField(nativeProgress,"wS"));
                    busy = bar.isVisible();
                    if(busy) activity = !"null".equals(west) && !west.isEmpty() ? west : middle;
                }
            }
            boolean hasVersion = nativeVersions.getSelectedItem()!=null && nativeVersions.isEnabled();
            connect.setEnabled(account!=null && hasVersion && nativePlay.isEnabled() && !busy);
            status.updateState(account!=null, hasVersion, nativePlay.isEnabled(), busy, activity);
            Object scene=call(mainPane,"getScene");
            if(scene!=defaultScene && nativeMode==null) showNative("Профиль и версии Legacy", "auto");
            if(nativeMode!=null && "auto".equals(nativeMode) && scene==defaultScene) home();
            if(nativeMode!=null && !"servers".equals(nativeMode)) {
                Object notices=field(defaultScene,"noticePanel");
                if((Boolean)call(notices,"isLoaded")) ((Component)call(notices,"get")).setVisible(false);
            }
        } catch(Exception failure) { System.err.println("[AFTERMATH skin] refresh: "+failure); }
    }

    private void showNative(String title, String mode) {
        nativeTitle.setText(title); nativeMode=mode; cards.show(views,"native");
        frame.validate(); original.validate();
        try { call(mainPane,"onResize"); } catch(Exception ignored) { }
    }

    private String serverAddress() {
        return community.getProperty("server.address", "87.76.54.60:25565").trim();
    }

    private void connectToServer() {
        refresh();
        if(!connect.isEnabled()) return;
        try {
            ClientPresentationSetup.prepare(root);
            ServerLaunch.start(loginForm, serverAddress());
            connect.setEnabled(false);
        } catch(Exception failure) { error(failure); }
    }

    private void home() {
        try { call(mainPane,"openDefaultScene"); setSidePanel(null); } catch(Exception ignored) { }
        nativeMode=null; cards.show(views,"home"); frame.validate(); frame.repaint();
    }

    private void showSettings() {
        try { call(mainPane,"openDefaultScene"); setSidePanel("SETTINGS"); showNative("Настройки Legacy Launcher", "settings"); }
        catch(Exception failure) { error(failure); }
    }

    private void showServers() {
        try {
            call(mainPane,"openDefaultScene"); setSidePanel(null);
            Component panel=(Component)call(field(defaultScene,"noticePanel"),"get"); panel.setVisible(true);
            showNative("Серверы и предложения Legacy Launcher", "servers");
            panel.setVisible(true);
        } catch(Exception failure) { error(failure); }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void setSidePanel(String name) throws Exception {
        Class<?> type=Class.forName("net.legacylauncher.ui.scenes.DefaultScene$SidePanel",true,frame.getClass().getClassLoader());
        Object value=name==null ? null : Enum.valueOf((Class)type,name);
        defaultScene.getClass().getMethod("setSidePanel",type).invoke(defaultScene,value);
    }

    private void nativeAction(String title,String mode,String method) {
        try { call(mainPane,method); showNative(title,mode); } catch(Exception failure) { error(failure); }
    }

    private void about() {
        JTextArea text=new JTextArea("Project Aftermath — пользовательское оформление Legacy Launcher 170.2.\n\n"+
            "Legacy Launcher принадлежит его авторам. Это неофициальная сборка Project Aftermath.\n"+
            "Исходные исполняемые файлы, JAR-файлы и библиотеки Legacy сохранены без изменений.\n"+
            "Оформление и плеер добавлены отдельным модулем.\n\n"+
            "Оригинальный проект: https://llaun.ch/\n"+
            "Лицензии и сведения о компонентах находятся в папке skin/notices.\n\n"+
            "Музыка запускается на громкости 12%. Пауза и уровень громкости сохраняются.");
        text.setEditable(false); text.setOpaque(false); text.setForeground(FG); text.setFont(font(13,false));
        Object[] options={"Закрыть", "Интерфейс Legacy"};
        int result=JOptionPane.showOptionDialog(frame,text,"О Project Aftermath",JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
        if(result==1) showServers();
    }

    private String communityCaption(String caption,String key) { return caption+(community.getProperty(key,"").trim().isEmpty()?" · скоро":""); }
    private void openCommunity(String key) {
        String value=community.getProperty(key,"").trim();
        if(value.isEmpty()) { JOptionPane.showMessageDialog(frame,"Приглашение в Discord пока не добавлено.","Discord Project Aftermath",JOptionPane.INFORMATION_MESSAGE); return; }
        try {
            URI uri=new URI(value);
            if(!"https".equalsIgnoreCase(uri.getScheme())) throw new IOException("Ожидается ссылка https://");
            Desktop.getDesktop().browse(uri);
        } catch(Exception failure) { error(failure); }
    }

    private void openFolder(Path path) {
        try { Files.createDirectories(path); Desktop.getDesktop().open(path.toFile()); } catch(Exception failure) { error(failure); }
    }
    private void error(Exception failure) { JOptionPane.showMessageDialog(frame,String.valueOf(failure.getMessage()),"Project Aftermath",JOptionPane.ERROR_MESSAGE); }
    static Object field(Object o,String name) throws Exception { return o.getClass().getField(name).get(o); }
    static Object privateField(Object o,String name) throws Exception {
        Class<?> type=o.getClass();
        while(type!=null) { try { Field f=type.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch(NoSuchFieldException ignored) { type=type.getSuperclass(); } }
        throw new NoSuchFieldException(name);
    }
    static Object call(Object o,String name) throws Exception { return o.getClass().getMethod(name).invoke(o); }
    private static String trackName(Path p) { return p.getFileName().toString().replaceFirst("(?i)\\.mp3$","").replaceFirst("_\\d{7,}$","").replace("_-_"," — ").replace('_',' '); }
    static Font font(int size,boolean bold) { return new Font("Consolas",bold?Font.BOLD:Font.PLAIN,size); }
    static JLabel label(String text,int size,boolean bold,Color color) { JLabel l=new JLabel(text);l.setFont(font(size,bold));l.setForeground(color);l.setAlignmentX(Component.LEFT_ALIGNMENT);return l; }
    static JLabel cap(String text) { return label(text,10,true,ORANGE); }
    static JButton button(String text,int size) {
        return new LauncherButton(text,size);
    }
    static void stretch(JComponent c,int height) { c.setMaximumSize(new Dimension(Integer.MAX_VALUE,height));c.setPreferredSize(new Dimension(280,height)); }
    static JPanel transparent(LayoutManager layout) { JPanel p=new JPanel(layout);p.setOpaque(false);p.setAlignmentX(Component.LEFT_ALIGNMENT);return p; }
    static JPanel row(int gap) { return transparent(new FlowLayout(FlowLayout.LEFT,gap,0)); }
    static JPanel column() { JPanel p=transparent(null);p.setLayout(new BoxLayout(p,BoxLayout.Y_AXIS));return p; }
    static JPanel card(int padding) { JPanel p=column();p.setOpaque(true);p.setBackground(CARD);p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),BorderFactory.createEmptyBorder(padding,padding,padding,padding)));return p; }
    static void gap(JPanel p,int height) { p.add(Box.createVerticalStrut(height)); }
    static final class Backdrop extends JPanel {
        final BufferedImage image;
        Backdrop(Path path) throws IOException { image=ImageIO.read(path.toFile()); }
        protected void paintComponent(Graphics g) {
            super.paintComponent(g); Graphics2D gg=(Graphics2D)g.create();
            double s=Math.max(getWidth()/(double)image.getWidth(),getHeight()/(double)image.getHeight());
            int w=(int)(image.getWidth()*s),h=(int)(image.getHeight()*s);
            gg.drawImage(image,(getWidth()-w)/2,(getHeight()-h)/2,w,h,null);
            gg.setPaint(new GradientPaint(0,0,new Color(13,19,22,210),getWidth(),0,new Color(13,19,22,110)));
            gg.fillRect(0,0,getWidth(),getHeight());gg.dispose();
        }
    }
}
