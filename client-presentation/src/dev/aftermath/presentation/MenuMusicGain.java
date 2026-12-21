package dev.aftermath.presentation;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.slf4j.LoggerFactory;

/** Keeps the native sound identity, so MusicManager can track and stop its own track normally. */
final class MenuMusicGain {
    private static final Map<SoundInstance,Float> BASE=new WeakHashMap<>();
    private static Field volumeField;
    private static boolean warned;
    static synchronized void capture(SoundInstance sound) {
        if(!(sound instanceof AbstractSoundInstance))return;
        try {
            // PlaySoundEvent runs before resolve(), so getVolume() dereferences a null Sound.
            // Read the raw gain field; Minecraft will apply the resolved sound's own gain later.
            float original=BASE.containsKey(sound)?BASE.get(sound):volumeField().getFloat(sound);
            BASE.put(sound,original);
            apply(sound,original);
        } catch(Exception failure) { report(failure); }
    }
    private static Field volumeField() {
        if(volumeField==null)volumeField=ObfuscationReflectionHelper.findField(AbstractSoundInstance.class,"f_119573_");
        return volumeField;
    }
    private static void report(Exception failure) {
        if(!warned){warned=true;LoggerFactory.getLogger("ProjectAftermath/Menu").warn("Could not apply menu music gain",failure);}
    }
    private static void apply(SoundInstance sound,float original) {
        try {
            volumeField().setFloat(sound,original*MenuAudioSettings.volume());
        } catch(Exception failure) { report(failure); }
    }
    static synchronized void refresh(Minecraft mc,boolean unmuting) {
        boolean active=false;
        for(var entry:BASE.entrySet()) {
            apply(entry.getKey(),entry.getValue());
            active|=mc.m_91106_().m_120403_(entry.getKey());
        }
        mc.m_91106_().m_120358_(SoundSource.MUSIC,mc.f_91066_.m_92147_(SoundSource.MUSIC));
        if(unmuting && !active && mc.f_91073_==null) {
            mc.m_91397_().m_120186_();
            mc.m_91397_().m_120184_(mc.m_91107_());
        }
    }
}
