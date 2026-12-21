package aftermath.skin;
import java.awt.*;
import java.awt.event.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Paint-only overlay: native widgets, models, listeners and cancellation remain intact. */
final class BootstrapSkin {
 private static Path root;
 static void start(Path app){
  root=app;
  Toolkit.getDefaultToolkit().addAWTEventListener(e -> {
   if((e.getID()==WindowEvent.WINDOW_OPENED || e.getID()==ComponentEvent.COMPONENT_SHOWN) && e.getSource() instanceof JFrame)inspect((JFrame)e.getSource());
  },AWTEvent.WINDOW_EVENT_MASK|AWTEvent.COMPONENT_EVENT_MASK);
 }
 static void inspect(JFrame f){
  if(!SwingUtilities.isEventDispatchThread()){SwingUtilities.invokeLater(() -> inspect(f));return;}
  if(!f.getClass().getName().equals("javax.swing.JFrame"))return;
  if(f.getRootPane().getClientProperty("project.bootstrap.skin")!=null){f.getGlassPane().setVisible(true);return;}
  String title=f.getTitle();if(title==null || !(title.contains("Legacy Launcher") || title.contains("Bootstrap")))return;
  JProgressBar bar=findBar(f.getContentPane());if(bar==null)return;
  try{
   Image icon=ImageIO.read(root.resolve("skin/icon.png").toFile());if(icon!=null)f.setIconImage(icon);
   Overlay overlay=new Overlay(f,bar,icon);f.setGlassPane(overlay);overlay.setVisible(true);
   f.getRootPane().putClientProperty("project.bootstrap.skin",Boolean.TRUE);
   final boolean[] changing={false};
   f.addPropertyChangeListener("title",e -> {
    if(!changing[0] && e.getNewValue() instanceof String && !((String)e.getNewValue()).startsWith("Project Aftermath")){
     changing[0]=true;f.setTitle(((String)e.getNewValue()).replaceFirst("^Legacy Launcher|^Bootstrap","Project Aftermath"));changing[0]=false;
    }
   });
   f.setTitle(title.replaceFirst("^Legacy Launcher|^Bootstrap","Project Aftermath"));
   f.setMinimumSize(new Dimension(460,174));f.setSize(460,174);f.setLocationRelativeTo(null);f.validate();f.repaint();
  }catch(Exception e){System.err.println("[Project Aftermath startup skin] "+e.getMessage());}
 }
 static JProgressBar findBar(Container p){for(Component c:p.getComponents()){if(c instanceof JProgressBar)return (JProgressBar)c;if(c instanceof Container){JProgressBar b=findBar((Container)c);if(b!=null)return b;}}return null;}
 static final class Overlay extends JComponent {
  final JFrame frame;final JProgressBar progress;final Image icon;final Timer clock;boolean captured;
  Overlay(JFrame f,JProgressBar p,Image i){frame=f;progress=p;icon=i;setOpaque(true);setFocusable(false);clock=new Timer(60,e -> repaint());}
  public boolean contains(int x,int y){return false;}
  public void addNotify(){super.addNotify();clock.start();}
  public void removeNotify(){clock.stop();super.removeNotify();}
  protected void paintComponent(Graphics graphics){
   Graphics2D g=(Graphics2D)graphics.create();g.setColor(new Color(0x0d0e0e));g.fillRect(0,0,getWidth(),getHeight());
   g.setColor(new Color(0x8b511e));g.drawRect(0,0,getWidth()-1,getHeight()-1);
   if(icon!=null)g.drawImage(icon,18,18,48,48,null);
   g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
   g.setFont(new Font("Consolas",Font.BOLD,17));g.setColor(new Color(0xe8e3d9));g.drawString("PROJECT AFTERMATH",82,37);
   String title=frame.getTitle();int split=title.lastIndexOf("::");String activity=split>=0?title.substring(split+2).trim():"Запуск лаунчера";
   g.setFont(new Font("Consolas",Font.PLAIN,11));g.setColor(new Color(0x99938a));g.drawString(activity,82,61);
   int x=20,y=getHeight()-25,width=Math.max(1,getWidth()-86);
   g.setColor(new Color(0x382719));g.fillRect(x,y,width,5);
   float value=(progress.getValue()-progress.getMinimum())/(float)Math.max(1,progress.getMaximum()-progress.getMinimum());
   g.setColor(new Color(0xce7a2e));g.fillRect(x,y,progress.isIndeterminate()?width/4:Math.round(width*value),5);
   g.drawString(progress.isIndeterminate()?"…":Math.round(value*100)+"%",x+width+11,y+6);
   paintButtons(g,frame.getContentPane());g.dispose();
   String capture=System.getProperty("projectaftermath.startup.capture");
   if(!captured && capture!=null && value>=.70f && getWidth()>200 && getHeight()>80){
    captured=true;
    try{
     java.awt.image.BufferedImage image=new java.awt.image.BufferedImage(getWidth(),getHeight(),java.awt.image.BufferedImage.TYPE_INT_RGB);
     Graphics2D recording=image.createGraphics();paintComponent(recording);recording.dispose();
     ImageIO.write(image,"png",Paths.get(capture).toFile());
    }catch(Exception failure){System.err.println("Startup capture: "+failure.getMessage());}
   }
  }
  void paintButtons(Graphics2D g,Container parent){
   for(Component c:parent.getComponents()){
    if(c instanceof AbstractButton && c.isVisible() && c.getWidth()>0){
     AbstractButton b=(AbstractButton)c;Point p=SwingUtilities.convertPoint(c,0,0,this);
     g.setColor(new Color(0x17120e));g.fillRect(p.x,p.y,c.getWidth(),c.getHeight());g.setColor(new Color(0x8b511e));g.drawRect(p.x,p.y,c.getWidth()-1,c.getHeight()-1);
     g.setFont(new Font("Consolas",Font.PLAIN,11));g.setColor(new Color(0xe8e3d9));String text=b.getText()==null?"":b.getText();FontMetrics m=g.getFontMetrics();g.drawString(text,p.x+Math.max(5,(c.getWidth()-m.stringWidth(text))/2),p.y+(c.getHeight()+m.getAscent()-m.getDescent())/2);
    }else if(c instanceof Container)paintButtons(g,(Container)c);
   }
  }
 }
}
