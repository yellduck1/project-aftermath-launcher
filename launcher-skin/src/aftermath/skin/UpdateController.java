package aftermath.skin;

import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import javax.swing.*;

final class UpdateController {
    private final JFrame frame;
    private final Path root;
    final JButton button=AftermathView.button("Проверить обновления",13);
    private UpdateRelease available;
    private boolean working;
    UpdateController(JFrame frame,Path root) {
        this.frame=frame;this.root=root;
        button.setFont(AftermathView.font(13,true));
        button.putClientProperty("project.update",Boolean.TRUE);
        button.setToolTipText("Проверить новую версию Project Aftermath на GitHub");
        button.addActionListener(event->{if(available==null)check(true);else offer();});
        javax.swing.Timer startup=new javax.swing.Timer(5000,event->check(false));startup.setRepeats(false);startup.start();
    }
    private void check(final boolean manual) {
        if(working)return;working=true;button.setEnabled(false);button.setText("Проверяю…");
        new SwingWorker<UpdateRelease,Void>() {
            protected UpdateRelease doInBackground() throws Exception { return UpdateRelease.latest(); }
            protected void done() {
                working=false;button.setEnabled(true);
                try {
                    UpdateRelease release=get();available=release.newerThan(UpdateRelease.CURRENT_VERSION)?release:null;
                    button.setText(available==null?"Проверить обновления":"Обновить до "+available.version);
                    button.putClientProperty("project.updateAvailable",available!=null);
                    button.repaint();
                    button.setToolTipText("Текущая версия: "+UpdateRelease.CURRENT_VERSION);
                    if(manual){if(available!=null)offer();else JOptionPane.showMessageDialog(frame,"Установлена последняя версия: "+UpdateRelease.CURRENT_VERSION,"Обновления",JOptionPane.INFORMATION_MESSAGE);}
                }catch(Exception failure){button.setText("Проверить обновления");button.setToolTipText(message(failure));if(manual)JOptionPane.showMessageDialog(frame,message(failure),"Обновления",JOptionPane.INFORMATION_MESSAGE);}
            }
        }.execute();
    }
    private void offer() {
        if(working || available==null)return;
        final UpdateRelease release=available;
        JTextArea notes=new JTextArea("Project Aftermath "+release.version+"\n\n"+release.notes+"\n\nРазмер: "+Math.round(release.size/1048576.0)+" МБ");
        notes.setEditable(false);notes.setOpaque(false);notes.setLineWrap(true);notes.setWrapStyleWord(true);notes.setColumns(48);notes.setRows(9);
        if(JOptionPane.showOptionDialog(frame,notes,"Доступно обновление",JOptionPane.DEFAULT_OPTION,JOptionPane.INFORMATION_MESSAGE,null,new String[]{"Скачать","Позже"},"Скачать")!=0)return;
        download(release);
    }
    private void download(final UpdateRelease release) {
        working=true;button.setEnabled(false);
        final JDialog dialog=new JDialog(frame,"Обновление Project Aftermath",false);
        JPanel panel=new JPanel(new BorderLayout(12,16));panel.setBackground(AftermathView.BG);panel.setBorder(BorderFactory.createEmptyBorder(20,24,20,24));
        JLabel label=AftermathView.label("Загрузка "+release.version,13,true,AftermathView.FG);
        JProgressBar progress=new JProgressBar(0,100);progress.setForeground(AftermathView.ORANGE);progress.setStringPainted(true);
        JButton cancel=AftermathView.button("Отмена",12);panel.add(label,BorderLayout.NORTH);panel.add(progress,BorderLayout.CENTER);panel.add(cancel,BorderLayout.SOUTH);
        dialog.setContentPane(panel);dialog.setSize(440,170);dialog.setLocationRelativeTo(frame);dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        final SwingWorker<Path,Integer> worker=new SwingWorker<Path,Integer>() {
            protected Path doInBackground() throws Exception {
                Path downloads=root.resolve("updates/downloads");Files.createDirectories(downloads);
                return release.download(Files.createTempDirectory(downloads,"v"+release.version+"-"),(bytes,total)->{if(isCancelled())throw new IOException("Загрузка отменена");publish((int)(bytes*100/total));});
            }
            protected void process(java.util.List<Integer> values) {progress.setValue(values.get(values.size()-1));}
            protected void done() {
                dialog.dispose();working=false;button.setEnabled(true);
                try {
                    if(isCancelled())return;
                    Path installer=get();
                    int choice=JOptionPane.showOptionDialog(frame,"Обновление скачано и проверено.\n\nУстановка начнётся после того, как ты закроешь игру и лаунчер.\nМиры и пользовательские настройки сохранятся.","Обновление готово",JOptionPane.DEFAULT_OPTION,JOptionPane.INFORMATION_MESSAGE,null,new String[]{"Установить после закрытия","Позже"},"Установить после закрытия");
                    if(choice==0){schedule(installer,release);button.setText("Готово к установке");button.setToolTipText("Обновление установится после закрытия игры и лаунчера");button.setEnabled(false);}
                }catch(Exception failure){JOptionPane.showMessageDialog(frame,message(failure),"Обновление не установлено",JOptionPane.ERROR_MESSAGE);}
            }
        };
        cancel.addActionListener(event->worker.cancel(true));dialog.addWindowListener(new WindowAdapter(){public void windowClosing(WindowEvent event){worker.cancel(true);}});
        worker.execute();dialog.setVisible(true);
    }
    private void schedule(Path installer,UpdateRelease release) throws Exception {
        Path helper=installer.getParent().resolve("Install-Update.ps1");
        try(InputStream input=UpdateController.class.getResourceAsStream("/aftermath/Install-Update.ps1")) {
            if(input==null)throw new IOException("Модуль установки отсутствует");Files.copy(input,helper,StandardCopyOption.REPLACE_EXISTING);
        }
        String pid=ManagementFactory.getRuntimeMXBean().getName().split("@")[0];
        StringBuilder pids=new StringBuilder(pid);
        try {
            Class<?> type=Class.forName("java.lang.ProcessHandle");Object current=type.getMethod("current").invoke(null);
            java.util.stream.Stream<?> children=(java.util.stream.Stream<?>)type.getMethod("descendants").invoke(current);
            try {for(Iterator<?> iterator=children.iterator();iterator.hasNext();)pids.append(',').append(type.getMethod("pid").invoke(iterator.next()));}finally{children.close();}
        }catch(ClassNotFoundException ignored) {throw new IOException("Для автоматической установки нужен Java 9 или новее");}
        String command="$ErrorActionPreference='Stop';$root="+decode(root.toAbsolutePath().toString())+";$installer="+decode(installer.toAbsolutePath().toString())+";$helper="+decode(helper.toAbsolutePath().toString())+";& ([scriptblock]::Create([IO.File]::ReadAllText($helper))) -Root $root -Installer $installer -ExpectedHash '"+release.sha256+"' -ExpectedSize "+release.size+" -WaitPids '"+pids+"'";
        String system=System.getenv("SystemRoot");
        new ProcessBuilder(Paths.get(system,"System32/WindowsPowerShell/v1.0/powershell.exe").toString(),"-NoProfile","-NonInteractive","-WindowStyle","Hidden","-Command",command).start();
    }
    private static String decode(String value) {return "([Text.Encoding]::Unicode.GetString([Convert]::FromBase64String('"+Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_16LE))+"')))";}
    private static String message(Throwable failure) {while(failure.getCause()!=null)failure=failure.getCause();return failure.getMessage()==null?failure.toString():failure.getMessage();}
}
