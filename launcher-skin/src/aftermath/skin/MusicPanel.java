package aftermath.skin;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;
import javax.swing.plaf.basic.BasicSliderUI;

/** Compact player with real playlist metadata, seeking and playback state. */
final class MusicPanel extends JPanel {
    final PlaylistMusic music;
    final JLabel title=AftermathView.label("Музыка",15,true,AftermathView.FG);
    final JLabel artist=AftermathView.label("",11,false,AftermathView.MUTED);
    final JLabel elapsed=AftermathView.label("0:00",10,false,AftermathView.MUTED);
    final JLabel duration=AftermathView.label("0:00",10,false,AftermathView.MUTED);
    final JLabel percent=AftermathView.label("12%",10,false,AftermathView.MUTED);
    final JLabel counter=AftermathView.label("",10,false,AftermathView.MUTED);
    final IconButton previous=new IconButton("previous","Предыдущий трек",false);
    final IconButton pause=new IconButton("play","Включить музыку",true);
    final IconButton next=new IconButton("next","Следующий трек",false);
    final IconButton mute=new IconButton("speaker","Выключить звук",false);
    final JSlider seek=new JSlider(0,1000,0),volume=new JSlider(0,30,12);
    final Timer clock;
    boolean reflecting;

    MusicPanel(PlaylistMusic music) {
        this.music=music;
        setOpaque(false);setLayout(new BorderLayout(0,12));
        setBorder(BorderFactory.createEmptyBorder(14,15,13,15));
        setPreferredSize(new Dimension(330,104));setMaximumSize(new Dimension(Integer.MAX_VALUE,104));
        setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel names=AftermathView.column();
        names.add(title);AftermathView.gap(names,4);names.add(artist);add(names,BorderLayout.NORTH);
        JPanel controls=AftermathView.transparent(new BorderLayout(12,0));
        pause.addActionListener(e -> music.togglePause());controls.add(pause,BorderLayout.WEST);
        volume.setOpaque(false);volume.setUI(new FineSliderUI(volume));volume.setPreferredSize(new Dimension(190,28));
        volume.getAccessibleContext().setAccessibleName("Громкость музыки");
        volume.addChangeListener(e -> {if(!reflecting)music.setVolume(volume.getValue(),!volume.getValueIsAdjusting());});
        controls.add(volume,BorderLayout.CENTER);percent.setPreferredSize(new Dimension(30,25));controls.add(percent,BorderLayout.EAST);
        add(controls,BorderLayout.SOUTH);clock=new Timer(200,e -> refresh());clock.setCoalesce(true);refresh();
    }

    public void addNotify(){super.addNotify();clock.start();}
    public void removeNotify(){clock.stop();super.removeNotify();}
    void refresh() {
        PlaylistMusic.State s=music.snapshot();reflecting=true;
        try {
            title.setText(s.unavailable?"Музыка недоступна":s.title);artist.setText(s.artist.isEmpty()?" ":s.artist);
            title.setToolTipText(s.title);artist.setToolTipText(s.artist);
            counter.setText(s.count==0?"":(s.index+1)+" / "+s.count);
            pause.kind=s.paused || s.unavailable?"play":"pause";
            pause.setToolTipText(s.paused?"Включить музыку":"Пауза");
            mute.kind=s.volume==0?"muted":"speaker";
            mute.setToolTipText(s.volume==0?"Вернуть звук":"Выключить звук");
            for(IconButton b:new IconButton[]{previous,pause,next,mute}){b.setEnabled(s.count>0);b.repaint();}
            seek.setEnabled(s.duration>0 && !s.unavailable);
            if(!seek.getValueIsAdjusting())seek.setValue(s.duration>0?(int)Math.round(1000*s.position/s.duration):0);
            elapsed.setText(time(seek.getValueIsAdjusting()?s.duration*seek.getValue()/1000d:s.position));duration.setText(time(s.duration));
            if(!volume.getValueIsAdjusting())volume.setValue(s.volume);
            percent.setText(s.volume+"%");
            pause.getAccessibleContext().setAccessibleName(pause.getToolTipText());
        }finally{reflecting=false;}
    }
    static String time(double millis) {int s=Math.max(0,(int)(millis/1000));return String.format(java.util.Locale.ROOT,"%d:%02d",s/60,s%60);}
    protected void paintComponent(Graphics g) {
        Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        TerminalControls.frame(gg,getWidth(),getHeight());gg.dispose();super.paintComponent(g);
    }

    static final class FineSliderUI extends BasicSliderUI {
        FineSliderUI(JSlider slider){super(slider);}
        protected Dimension getThumbSize(){return new Dimension(10,10);}
        public void paintFocus(Graphics g){}
        public void paintTrack(Graphics g) {
            Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            int y=trackRect.y+trackRect.height/2-1;
            gg.setColor(new Color(0x4c3623));gg.fillRect(trackRect.x,y,trackRect.width,2);
            gg.setColor(AftermathView.ORANGE);gg.fillRect(trackRect.x,y,Math.max(0,thumbRect.x+thumbRect.width/2-trackRect.x),2);gg.dispose();
        }
        public void paintThumb(Graphics g){Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);gg.setColor(slider.isEnabled()?AftermathView.ORANGE:AftermathView.MUTED);gg.fillRect(thumbRect.x+2,thumbRect.y,6,10);gg.dispose();}
        protected void scrollDueToClickInTrack(int direction){int x=slider.getMousePosition()==null?thumbRect.x:slider.getMousePosition().x;slider.setValue(valueForXPosition(x));}
    }

    static final class IconButton extends JButton {
        String kind;final boolean accent;
        IconButton(String kind,String tooltip,boolean accent) {
            this.kind=kind;this.accent=accent;setPreferredSize(new Dimension(accent?38:28,34));
            setContentAreaFilled(false);setBorderPainted(false);setFocusPainted(false);setOpaque(false);
            setToolTipText(tooltip);getAccessibleContext().setAccessibleName(tooltip);setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        protected void paintComponent(Graphics g) {
            Graphics2D gg=(Graphics2D)g.create();gg.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            boolean hover=getModel().isRollover() && isEnabled();
            gg.setColor(new Color(hover?0x2c1d10:0x0d0e0e));gg.fillRect(0,0,getWidth(),getHeight());
            gg.setColor(isEnabled()?(accent || hover?AftermathView.ORANGE:TerminalControls.EDGE):new Color(0x514232));
            gg.drawRect(0,0,getWidth()-1,getHeight()-1);gg.fillRect(0,0,accent?2:1,getHeight());
            gg.translate(getWidth()/2.0,getHeight()/2.0);gg.setColor(isEnabled()?(accent || hover?AftermathView.ORANGE:AftermathView.FG):AftermathView.MUTED);gg.setStroke(new BasicStroke(1.3f,BasicStroke.CAP_SQUARE,BasicStroke.JOIN_MITER));
            if("play".equals(kind)){Path2D p=new Path2D.Double();p.moveTo(-3,-6);p.lineTo(6,0);p.lineTo(-3,6);p.closePath();gg.fill(p);}
            else if("pause".equals(kind)){gg.fillRoundRect(-5,-6,3,12,1,1);gg.fillRoundRect(2,-6,3,12,1,1);}
            else if("previous".equals(kind) || "next".equals(kind)) {
                if("previous".equals(kind))gg.scale(-1,1);
                Path2D p=new Path2D.Double();p.moveTo(-5,-5);p.lineTo(3,0);p.lineTo(-5,5);p.closePath();gg.fill(p);gg.drawLine(5,-5,5,5);
            }else if("list".equals(kind)){for(int y=-5;y<=5;y+=5){gg.fillOval(-7,y-1,2,2);gg.drawLine(-2,y,7,y);}}
            else {
                Path2D p=new Path2D.Double();p.moveTo(-7,-3);p.lineTo(-4,-3);p.lineTo(0,-6);p.lineTo(0,6);p.lineTo(-4,3);p.lineTo(-7,3);p.closePath();gg.draw(p);
                if("muted".equals(kind)){gg.drawLine(4,-3,9,3);gg.drawLine(4,3,9,-3);}else{gg.draw(new Arc2D.Double(-1,-6,10,12,-55,110,Arc2D.OPEN));}
            }
            gg.dispose();
        }
    }
}
