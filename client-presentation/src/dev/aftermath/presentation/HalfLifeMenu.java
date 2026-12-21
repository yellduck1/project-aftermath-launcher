package dev.aftermath.presentation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

/** Retains the original menu actions while presenting a Half-Life 2 style text column. */
final class HalfLifeMenu extends Screen {
    private static final ResourceLocation BG=new ResourceLocation("aftermath_factions","textures/gui/title_bg.png");
    private static final ResourceLocation FONT=new ResourceLocation("aftermath_factions","hud");
    private static final ResourceLocation LOGO=new ResourceLocation("aftermath_presentation","textures/gui/logo.png");
    private final Screen original;
    private int left, top;
    HalfLifeMenu(Screen original) { super(text("Project Aftermath"));this.original=original; }
    static MutableComponent text(String value) { return Component.m_237113_(value).m_130938_(style->style.m_131150_(FONT)); }

    @Override protected void m_7856_() {
        // Original button listeners keep their account, settings and launch behavior.
        original.m_6575_(f_96541_,f_96543_,f_96544_);
        List<Button> source=new ArrayList<>();
        for(var child:original.m_6702_()) if(child instanceof Button button) source.add(button);
        left=Math.max(30,(int)(f_96543_*0.065));
        int spacing=23;
        top=Math.min((int)(f_96544_*0.55),f_96544_-source.size()*spacing-40);
        top=Math.max(95,top);
        for(int i=0;i<source.size();i++) {
            Button nativeButton=source.get(i);
            MenuButton button=new MenuButton(left,top+i*spacing,240,20,nativeButton);
            m_142416_(button);
        }
        m_142416_(new MusicSlider(Math.max(left,f_96543_-224),f_96544_-45,190,24));
    }

    @Override public void m_88315_(GuiGraphics graphics,int mouseX,int mouseY,float partialTick) {
        graphics.m_280398_(BG,0,0,0,0f,0f,f_96543_,f_96544_,f_96543_,f_96544_);
        graphics.m_280509_(0,0,f_96543_,f_96544_,0x25000000);
        int titleY=top-66;
        graphics.m_280398_(LOGO,left,titleY+2,0,0f,0f,34,34,34,34);
        graphics.m_280168_().m_85836_();
        graphics.m_280168_().m_85837_(left+45,titleY,0);
        graphics.m_280168_().m_85841_(4f,4f,1f);
        graphics.m_280614_(f_96547_,text("AFTERMATH"),0,0,-1186086,false);
        graphics.m_280168_().m_85849_();
        super.m_88315_(graphics,mouseX,mouseY,partialTick);
        graphics.m_280614_(f_96547_,text("MINECRAFT 1.20.1  //  FORGE"),left,f_96544_-16,0xff77756f,false);
    }
    @Override public boolean m_6913_() { return false; }

    private static final class MenuButton extends Button {
        MenuButton(int x,int y,int width,int height,Button original) {
            super(x,y,width,height,original.m_6035_().m_6881_().m_130938_(style->style.m_131150_(FONT)),button->original.m_5691_(),f_252438_);
            f_93623_=original.f_93623_;
        }
        @Override public void m_87963_(GuiGraphics graphics,int mouseX,int mouseY,float tick) {
            boolean selected=m_198029_();
            int x=m_252754_(),y=m_252907_();
            int end=Math.max(1,(int)(f_93618_*0.86f));
            int strength=!f_93623_?66:selected?255:190;
            // Only the left edge closes; the horizontal strokes disappear before the right edge.
            for(int column=0;column<end;column++) {
                float fade=(float)Math.pow(1-column/(float)(end-1),1.6);
                int alpha=Math.round(strength*fade);
                int edge=(alpha<<24)|0xce7a2e;
                int fill=(Math.round((selected?130:90)*fade)<<24)|0x0d0e0e;
                graphics.m_280509_(x+column,y+1,x+column+1,y+f_93619_-1,fill);
                graphics.m_280509_(x+column,y,x+column+1,y+1,edge);
                graphics.m_280509_(x+column,y+f_93619_-1,x+column+1,y+f_93619_,edge);
            }
            graphics.m_280509_(x,y,x+2,y+f_93619_,(strength<<24)|0xce7a2e);
            graphics.m_280614_(Minecraft.m_91087_().f_91062_,m_6035_(),x+11,y+6,
                    !f_93623_?0xff66635c:selected?0xffe2a04a:0xffe8e3d9,false);
        }
    }

    private static final class MusicSlider extends AbstractSliderButton {
        MusicSlider(int x,int y,int width,int height) {
            super(x,y,width,height,text(""),MenuAudioSettings.volume());m_5695_();
        }
        @Override protected void m_5695_() { m_93666_(text("МУЗЫКА МЕНЮ  "+Math.round(f_93577_*100)+"%")); }
        @Override protected void m_5697_() {
            boolean unmuting=MenuAudioSettings.volume()==0 && f_93577_>0;
            MenuAudioSettings.set((float)f_93577_);
            Minecraft mc=Minecraft.m_91087_();
            MenuMusicGain.refresh(mc,unmuting);
        }
        @Override public void m_87963_(GuiGraphics graphics,int mouseX,int mouseY,float tick) {
            int x=m_252754_(),y=m_252907_();
            graphics.m_280614_(Minecraft.m_91087_().f_91062_,m_6035_(),x,y,0xff99938a,false);
            graphics.m_280509_(x,y+17,x+f_93618_,y+18,0xff69421f);
            int knob=x+4+(int)(f_93577_*(f_93618_-8));
            graphics.m_280509_(x,y+17,knob,y+18,0xffce7a2e);
            graphics.m_280509_(knob-2,y+14,knob+2,y+22,0xffe2a04a);
        }
    }
}
