package aftermath.skin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Migrates only the presentation settings needed by the bundled early-window provider. */
final class ClientPresentationSetup {
    static void prepare(Path root) throws IOException {
        Path game = root.resolve("game");
        MenuMusicSetup.enable(game);
        if(!Files.isRegularFile(game.resolve("mods/SimpleCustomEarlyLoading-2.2-forge.jar"))) return;
        Path config = game.resolve("config/fml.toml");
        List<String> lines = Files.isRegularFile(config)
                ? Files.readAllLines(config, StandardCharsets.UTF_8) : new ArrayList<String>();
        String setting = "earlyWindowProvider = \"SimpleCustomEarlyLoading\"";
        boolean found = false, changed = false;
        for(int i=0;i<lines.size();i++) if(lines.get(i).trim().startsWith("earlyWindowProvider =")) {
            found = true;
            if(!setting.equals(lines.get(i))) { lines.set(i, setting); changed = true; }
        }
        if(!found) { lines.add(setting); changed = true; }
        if(changed) { Files.createDirectories(config.getParent()); Files.write(config, lines, StandardCharsets.UTF_8); }
    }
}
