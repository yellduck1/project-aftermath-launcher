package aftermath.skin;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;

/** Deterministic button styling, including hover, keyboard focus and disabled state. */
final class LauncherButton extends JButton {
    LauncherButton(String text,int size) {
        super(text);setFont(AftermathView.font(size,false));setForeground(AftermathView.FG);
        setContentAreaFilled(false);setFocusPainted(false);setBorderPainted(false);setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(10,15,10,15));
        setAlignmentX(Component.LEFT_ALIGNMENT);setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
    protected void paintComponent(Graphics g) {
        Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);gg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        boolean primary=Boolean.TRUE.equals(getClientProperty("project.primary"));
        boolean link=Boolean.TRUE.equals(getClientProperty("project.link"));
        boolean caption=Boolean.TRUE.equals(getClientProperty("project.caption"));
        boolean update=Boolean.TRUE.equals(getClientProperty("project.update"));
        boolean updateAvailable=Boolean.TRUE.equals(getClientProperty("project.updateAvailable"));
        boolean hover=getModel().isRollover() && isEnabled(),down=getModel().isPressed();
        if(!caption) {
            gg.setColor(new Color(down?0x302013:(hover?0x302013:(updateAvailable && isEnabled()?0x442713:update?0x21170e:0x0d0e0e))));
            gg.fillRect(0,0,getWidth(),getHeight());
            gg.setColor(!isEnabled()?new Color(0x514232):(hover || hasFocus() || updateAvailable?new Color(0xe29442):new Color(primary || update?0xb76c27:0x8b511e)));
            gg.drawRect(0,0,getWidth()-1,getHeight()-1);
            gg.setColor(isEnabled()?AftermathView.ORANGE:new Color(0x6f5032));
            gg.fillRect(0,0,primary || hover || update?3:2,getHeight());
        }
        if(hasFocus() && !caption){gg.setColor(new Color(210,123,44,100));gg.drawRect(3,3,getWidth()-7,getHeight()-7);}
        gg.setFont(getFont());FontMetrics metrics=gg.getFontMetrics();String text=getText()==null?"":getText();
        if(!caption)text=text.toUpperCase(java.util.Locale.ROOT);
        gg.setColor(isEnabled()?(hover?new Color(0xffe3bb):(caption?getForeground():update?new Color(0xefae61):AftermathView.FG)):new Color(0x7f7468));
        int x=getHorizontalAlignment()==SwingConstants.LEFT?Math.max(caption?0:12,getInsets().left):(getWidth()-metrics.stringWidth(text))/2;
        int y=(getHeight()-metrics.getHeight())/2+metrics.getAscent();
        gg.clipRect(0,0,getWidth()-(primary?40:0),getHeight());gg.drawString(text,x,y);gg.setClip(null);
        if(primary){int ax=getWidth()-25,ay=getHeight()/2;gg.setColor(isEnabled()?AftermathView.ORANGE:AftermathView.MUTED);gg.setStroke(new BasicStroke(1.2f));gg.drawLine(ax-7,ay,ax+5,ay);gg.drawLine(ax+1,ay-4,ax+5,ay);gg.drawLine(ax+1,ay+4,ax+5,ay);}
        gg.dispose();
    }
}
