package aftermath.skin;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.io.IOException;
import java.util.*;

final class MenuMusicSetup {
    static final String PACK="Project-Aftermath-Menu-Music.zip";
    static void enable(Path game) throws IOException {
        if(!Files.isRegularFile(game.resolve("resourcepacks").resolve(PACK)))return;
        Path options=game.resolve("options.txt");
        List<String> lines=Files.isRegularFile(options)?Files.readAllLines(options,StandardCharsets.UTF_8):new ArrayList<String>();
        String id="\"file/"+PACK+"\"";boolean found=false,changed=false;
        for(int i=0;i<lines.size();i++)if(lines.get(i).startsWith("resourcePacks:")) {
            found=true;String line=lines.get(i);
            if(!line.contains(id)) {
                int end=line.lastIndexOf(']'),start=line.indexOf('[');
                if(start<0 || end<start)throw new IOException("Invalid resourcePacks option");
                String body=line.substring(start+1,end).trim();
                lines.set(i,line.substring(0,end)+(body.isEmpty()?"":",")+id+"]");changed=true;
            }
        }
        if(!found){lines.add("resourcePacks:["+id+"]");changed=true;}
        if(changed){Files.createDirectories(game);Files.write(options,lines,StandardCharsets.UTF_8);}
    }
}
