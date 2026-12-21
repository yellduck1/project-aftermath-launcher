package aftermath.skin;

import java.awt.*;
import javax.swing.*;

/** A visible launch-state indicator. It never enables or bypasses native controls. */
final class ReadinessBadge extends JLabel {
    private boolean ready;
    ReadinessBadge() {
        super("Проверка готовности…");
        setOpaque(false);
        setFont(AftermathView.font(13,true));
        setBorder(BorderFactory.createEmptyBorder(9,38,9,14));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setPreferredSize(new Dimension(620,38));
        setMaximumSize(new Dimension(Integer.MAX_VALUE,38));
        setMinimumSize(new Dimension(260,38));
    }
    void updateState(boolean hasProfile,boolean hasVersion,boolean nativeEnabled,boolean busy,String activity) {
        ready=hasProfile && hasVersion && nativeEnabled && !busy;
        if(busy) setText(activity==null || activity.trim().isEmpty() || "null".equals(activity)?"Идёт подготовка запуска…":activity);
        else if(!hasVersion) setText("Версия игры ещё не готова");
        else if(!hasProfile) setText("Выберите профиль для входа");
        else if(!nativeEnabled) setText("Лаунчер ещё готовит запуск");
        else setText("Готово к запуску");
        setForeground(ready?new Color(0xb7dca4):new Color(0xf0b0a2));
        setToolTipText(getText());
        getAccessibleContext().setAccessibleDescription((ready?"Готово. ":"Не готово. ")+getText());
        repaint();
    }
    boolean isReady(){return ready;}
    protected void paintComponent(Graphics g) {
        Graphics2D gg=(Graphics2D)g.create();
        gg.setColor(ready?new Color(16,30,17,235):new Color(37,18,16,235));
        gg.fillRect(0,0,getWidth(),getHeight());
        Color accent=ready?new Color(0x79b761):new Color(0xd56953);
        gg.setColor(ready?new Color(62,99,48):new Color(118,53,40));
        gg.drawRect(0,0,getWidth()-1,getHeight()-1);
        gg.setColor(accent);gg.fillRect(0,0,3,getHeight());
        gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        gg.setStroke(new BasicStroke(2f,BasicStroke.CAP_SQUARE,BasicStroke.JOIN_MITER));
        int x=21,y=getHeight()/2;
        if(ready){gg.drawLine(x-6,y,x-2,y+4);gg.drawLine(x-2,y+4,x+6,y-5);}
        else {gg.drawLine(x-4,y-4,x+4,y+4);gg.drawLine(x-4,y+4,x+4,y-4);}
        gg.dispose();super.paintComponent(g);
    }
}
