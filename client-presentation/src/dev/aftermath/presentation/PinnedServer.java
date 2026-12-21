package dev.aftermath.presentation;

import java.io.InputStream;
import java.util.Arrays;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Compiled against Forge's production SRG names; runs only in the client. */
@Mod.EventBusSubscriber(modid="aftermath_presentation", value=Dist.CLIENT, bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class PinnedServer {
    private static final Logger LOG = LoggerFactory.getLogger("ProjectAftermath/ServerList");
    private static final String HOST = "87.76.54.60";
    private static final String ADDRESS = HOST + ":25565";
    private static final String NAME = "\u00a76\u00a7lPROJECT AFTERMATH\u00a7r";
    private static byte[] icon;

    @SubscribeEvent
    public static void opened(ScreenEvent.Init.Post event) {
        if(!(event.getScreen() instanceof JoinMultiplayerScreen screen)) return;
        try {
            if(icon == null) try(InputStream input = PinnedServer.class.getResourceAsStream("/assets/aftermath_presentation/server-icon.png")) {
                if(input != null) icon = input.readAllBytes();
            }
            ServerList list = screen.m_99732_();
            if(list == null) return;
            ServerData chosen = null;
            int originalIndex = -1;
            boolean changed = false;
            for(int i=0;i<list.m_105445_();i++) {
                ServerData current = list.m_105432_(i);
                if(matches(current.f_105363_)) { chosen=current; originalIndex=i; break; }
            }
            if(chosen == null) {
                chosen = new ServerData(NAME, ADDRESS, false);
                list.m_233842_(chosen, false);
                originalIndex = list.m_105445_()-1;
                changed = true;
            }
            if(!NAME.equals(chosen.f_105362_)) { chosen.f_105362_=NAME; changed=true; }
            if(!ADDRESS.equals(chosen.f_105363_)) { chosen.f_105363_=ADDRESS; changed=true; }
            if(icon != null && !Arrays.equals(icon, chosen.m_271916_())) { chosen.m_271813_(icon.clone()); changed=true; }
            // Move through adjacent swaps to preserve the order of all other servers.
            for(int i=originalIndex;i>0;i--) { list.m_105434_(i,i-1); changed=true; }
            if(changed) {
                list.m_105442_();
                for(var child : screen.m_6702_()) if(child instanceof ServerSelectionList selection) selection.m_99797_(list);
                LOG.info("Project Aftermath is pinned first with its server icon");
            }
        } catch(Exception failure) { LOG.warn("Could not update the Project Aftermath server entry", failure); }
    }

    private static boolean matches(String address) {
        return HOST.equalsIgnoreCase(address.trim()) || ADDRESS.equalsIgnoreCase(address.trim());
    }
}
