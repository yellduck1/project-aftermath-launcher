package aftermath.skin;

import java.nio.file.*;
import java.util.Properties;
import java.io.*;

/** Exercises the paused playlist without opening an audio device. */
public final class PlaylistSelfTest {
    public static void main(String[] args) throws Exception {
        Path prefs=Files.createTempDirectory("project-aftermath-player-test-").resolve("music.properties");
        Files.write(prefs,"paused=true\nvolume=12\n".getBytes("UTF-8"));
        AftermathSkinAgent.Listener listener=new AftermathSkinAgent.Listener(){public void trackChanged(Path p,String s){}public void stateChanged(boolean p){}};
        PlaylistMusic player=new PlaylistMusic(Paths.get(args[0]),prefs,listener);
        player.start();long end=System.nanoTime()+10_000_000_000L;
        while(!player.snapshot().metadataReady && System.nanoTime()<end)Thread.sleep(20);
        require(player.snapshot().metadataReady,"metadata scan did not finish");
        require(player.trackCount()>0,"expected supplied tracks");
        int count=player.trackCount();
        for(int i=0;i<player.trackCount();i++) {
            player.select(i);PlaylistMusic.State s=player.snapshot();
            require(s.duration>30_000 && s.duration<900_000,"invalid duration for "+s.title);
            require(!s.title.contains("_") && !s.title.endsWith(".mp3"),"unclean title");
            require(s.paused,"selection unexpectedly started playback");
        }
        player.select(0);player.previous();require(player.snapshot().index==count-1,"previous did not wrap");
        player.next();require(player.snapshot().index==0,"next did not wrap");
        player.seekFraction(.5);PlaylistMusic.State middle=player.snapshot();
        require(Math.abs(middle.position-middle.duration/2)<1,"seek position is wrong");
        player.previous();require(player.snapshot().index==0 && player.snapshot().position==0,"previous should restart a playing-position track");
        player.setVolume(80,true);require(player.volumePercent()==30,"quiet upper limit missing");
        player.toggleMute();require(player.volumePercent()==0,"mute failed");
        player.toggleMute();require(player.volumePercent()==30,"unmute did not restore gain");
        player.setVolume(5,true);player.select(Math.min(2,count-1));
        PlaylistMusic restored=new PlaylistMusic(Paths.get(args[0]),prefs,listener);
        require(restored.snapshot().index==Math.min(2,count-1) && restored.snapshot().paused && restored.volumePercent()==5,"preferences did not round-trip");
        player.stop();restored.stop();
        require(player.isStopped(),"player did not stop");
        System.out.println("PASS metadata for supplied tracks, clean titles, previous/next, paused seeking, mute, gain cap and saved settings; no audio device opened");
    }
    private static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
}
