package dev.aftermath.presentation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="aftermath_presentation",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class MenuEvents {
    private static final SoundEvent HOVER=SoundEvent.m_262824_(new ResourceLocation("aftermath_presentation","ui.hover"));
    private static final SoundEvent CLICK=SoundEvent.m_262824_(new ResourceLocation("aftermath_presentation","ui.click"));
    private static Screen hoverScreen;
    private static AbstractWidget hovered;
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void open(ScreenEvent.Opening event) {
        Screen candidate=event.getNewScreen();
        if(candidate!=null && (candidate instanceof TitleScreen ||
                candidate.getClass().getName().equals("dev.aftermath.factions.client.AftermathTitleScreen"))) {
            event.setNewScreen(new HalfLifeMenu(candidate));
        } else if(candidate instanceof net.minecraftforge.client.gui.ModListScreen) {
            event.setNewScreen(new ModCatalogScreen(event.getCurrentScreen()));
        }
    }
    @SubscribeEvent
    public static void sound(PlaySoundEvent event) {
        SoundInstance source=event.getSound();
        if(source==null) return;
        String id=source.m_7904_().toString();
        if("minecraft:music.menu".equals(id)) {
            MenuMusicGain.capture(source);
        } else if("minecraft:ui.button.click".equals(id)) {
            event.setSound(SimpleSoundInstance.m_119755_(CLICK,1f,0.45f));
        }
    }
    @SubscribeEvent
    public static void hover(ScreenEvent.Render.Post event) {
        AbstractWidget current=null;
        for(var child:event.getScreen().m_6702_()) {
            if(child instanceof Button button && button.f_93623_ && button.f_93624_ &&
                    button.m_5953_(event.getMouseX(),event.getMouseY())) { current=button;break; }
        }
        if(hoverScreen!=event.getScreen()) { hoverScreen=event.getScreen();hovered=null; }
        if(current!=null && current!=hovered) {
            Minecraft.m_91087_().m_91106_().m_120367_(SimpleSoundInstance.m_119755_(HOVER,1f,0.32f));
        }
        hovered=current;
    }
}
