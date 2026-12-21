package dev.aftermath.presentation;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.LoggerFactory;

final class MenuAudioSettings {
    private static boolean loaded;
    private static float volume = 0.18f;
    private static Path path() { return FMLPaths.CONFIGDIR.get().resolve("project-aftermath-menu.properties"); }
    static float volume() {
        if(!loaded) {
            loaded=true;
            try(InputStream input=Files.newInputStream(path())) {
                Properties values=new Properties(); values.load(input);
                volume=clamp(Float.parseFloat(values.getProperty("music.volume","0.18")));
            } catch(NoSuchFileException ignored) { }
            catch(Exception failure) { LoggerFactory.getLogger("ProjectAftermath/Menu").warn("Could not read menu volume",failure); }
        }
        return volume;
    }
    static void set(float value) {
        volume=clamp(value); loaded=true;
        Properties values=new Properties();values.setProperty("music.volume",Float.toString(volume));
        try {
            Files.createDirectories(path().getParent());
            Path temporary=path().resolveSibling(path().getFileName()+".tmp");
            try(OutputStream output=Files.newOutputStream(temporary)) { values.store(output,"Project Aftermath - menu music only"); }
            Files.move(temporary,path(),StandardCopyOption.REPLACE_EXISTING);
        } catch(IOException failure) { LoggerFactory.getLogger("ProjectAftermath/Menu").warn("Could not save menu volume",failure); }
    }
    static float clamp(float value) { return Float.isFinite(value)?Math.max(0,Math.min(1,value)):0.18f; }
}
