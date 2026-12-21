package aftermath.skin;

import java.awt.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicComboBoxUI;

/** Presentation-only controls with native models and event handling intact. */
final class TerminalControls {
    static final Color INK=new Color(0x0d0e0e), EDGE=new Color(0x8b511e);
    private TerminalControls() { }
    static void frame(Graphics2D g,int width,int height) {
        g.setColor(new Color(12,14,15,224));g.fillRect(0,0,width,height);
        g.setColor(new Color(139,81,30,155));g.drawRect(0,0,width-1,height-1);
        g.setColor(new Color(194,111,37,210));
        int k=10;
        g.drawLine(0,0,k,0);g.drawLine(0,0,0,k);
        g.drawLine(width-1,height-1,width-k-1,height-1);g.drawLine(width-1,height-1,width-1,height-k-1);
    }
    static final class ComboUI extends BasicComboBoxUI {
        protected JButton createArrowButton() {
            JButton arrow=new JButton(){
                protected void paintComponent(Graphics g) {
                    g.setColor(INK);g.fillRect(0,0,getWidth(),getHeight());
                    g.setColor(isEnabled()?AftermathView.ORANGE:AftermathView.MUTED);
                    int x=getWidth()/2,y=getHeight()/2;g.drawLine(x-4,y-2,x,y+2);g.drawLine(x,y+2,x+4,y-2);
                }
            };
            arrow.setPreferredSize(new Dimension(22,24));arrow.setBorder(BorderFactory.createEmptyBorder());arrow.setFocusPainted(false);return arrow;
        }
        public void paintCurrentValueBackground(Graphics g,Rectangle bounds,boolean focused) {
            g.setColor(INK);g.fillRect(bounds.x,bounds.y,bounds.width,bounds.height);
        }
    }
    static final class CheckIcon implements Icon {
        public int getIconWidth(){return 14;}
        public int getIconHeight(){return 14;}
        public void paintIcon(Component c,Graphics g,int x,int y) {
            g.setColor(INK);g.fillRect(x,y,13,13);g.setColor(c.isEnabled()?EDGE:AftermathView.MUTED);g.drawRect(x,y,12,12);
            if(c instanceof AbstractButton && ((AbstractButton)c).isSelected()) {
                g.setColor(AftermathView.ORANGE);g.drawLine(x+3,y+6,x+5,y+9);g.drawLine(x+5,y+9,x+10,y+3);
            }
        }
    }
}
