package aftermath.skin;

import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.awt.geom.*;
import java.io.InputStream;
import java.nio.file.*;
import javax.swing.*;

/** Restrained terminal typography, matching the rest of the launcher. */
final class HeroTitle extends JComponent {
    final Font face;
    HeroTitle(Path root) throws Exception {
        face=new Font("Consolas",Font.PLAIN,1);
        if(face.canDisplayUpTo("ВЫЖИВАНИЕ ПОСЛЕ КАТАСТРОФЫ")!=-1)throw new IllegalStateException("Display font lacks Cyrillic");
        setAlignmentX(Component.LEFT_ALIGNMENT);setPreferredSize(new Dimension(600,128));setMaximumSize(new Dimension(Integer.MAX_VALUE,128));setMinimumSize(new Dimension(350,128));
        setName("Выживание после катастрофы");
    }
    protected void paintComponent(Graphics g) {
        Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);gg.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        draw(gg,"ВЫЖИВАНИЕ",45,50,new Color(0xbc8345));
        draw(gg,"ПОСЛЕ КАТАСТРОФЫ",26,92,new Color(0xa77a48));
        gg.setColor(new Color(169,105,43,100));
        gg.fillRect(2,116,Math.max(0,Math.min(280,getWidth()-12)),1);gg.dispose();
    }
    private void draw(Graphics2D g,String text,float size,int baseline,Color color) {
        Font type=face.deriveFont(size).deriveFont(java.util.Collections.singletonMap(TextAttribute.TRACKING,Float.valueOf(.065f)));
        TextLayout layout=new TextLayout(text,type,g.getFontRenderContext());
        Shape outline=layout.getOutline(null);Rectangle2D bounds=outline.getBounds2D();
        double scale=Math.min(1,(getWidth()-12)/bounds.getWidth());
        AffineTransform tx=new AffineTransform();tx.translate(2,baseline);tx.scale(scale,1);
        Shape shape=tx.createTransformedShape(outline);
        g.setColor(color);g.fill(shape);
    }
}
