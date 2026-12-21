package aftermath.skin;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import javazoom.jl.decoder.*;

/** Local playlist, independent from Legacy's launcher and game processes. */
class PlaylistMusic implements Runnable {
    private final Object gate = new Object();
    private final List<Path> tracks = new ArrayList<Path>();
    private final Path preferences;
    private final AftermathSkinAgent.Listener listener;
    private final double[] durations;
    private volatile boolean paused, suspended = true, stopping, disabled, metadataReady;
    private volatile int index, generation, volume = 12, restoreVolume = 12;
    private volatile double position, requestedPosition;
    private Thread worker;

    PlaylistMusic(Path directory, Path preferences, AftermathSkinAgent.Listener listener) throws IOException {
        this.preferences=preferences; this.listener=listener;
        if(Files.isDirectory(directory)) try(DirectoryStream<Path> files=Files.newDirectoryStream(directory)) {
            for(Path file:files) if(Files.isRegularFile(file) && file.toString().toLowerCase(Locale.ROOT).endsWith(".mp3")) tracks.add(file);
        }
        Collections.sort(tracks, Comparator.comparing(p -> p.getFileName().toString(), String.CASE_INSENSITIVE_ORDER));
        durations=new double[tracks.size()];
        Properties props=new Properties();
        if(Files.isRegularFile(preferences)) try(InputStream input=Files.newInputStream(preferences)) {
            props.load(input); volume=clamp(Integer.parseInt(props.getProperty("volume","12")),0,30);
            paused=Boolean.parseBoolean(props.getProperty("paused","false"));
            String selected=props.getProperty("track","");
            for(int i=0;i<tracks.size();i++) if(tracks.get(i).getFileName().toString().equals(selected)) index=i;
        } catch(Exception ignored) { volume=12; paused=false; }
        restoreVolume=volume>0?volume:12;
        listener.stateChanged(paused); announce();
    }

    boolean hasTracks() { return !tracks.isEmpty(); }
    int volumePercent() { return volume; }
    int trackCount() { return tracks.size(); }
    String trackTitle(int item) { return names(tracks.get(item))[0]; }
    State snapshot() {
        synchronized(gate) {
            Path file=tracks.isEmpty()?null:tracks.get(index);
            String[] names=file==null?new String[]{"Музыка не найдена",""}:names(file);
            double duration=file==null?0:durations[index];
            return new State(index,tracks.size(),names[0],names[1],position,duration,volume,
                    paused,suspended,disabled,metadataReady);
        }
    }

    void start() {
        synchronized(gate) {
            if(worker==null && hasTracks()) { worker=new Thread(this,"ProjectAftermath-music");worker.setDaemon(true);worker.start(); }
        }
    }
    void setVolume(int value,boolean persist) { volume=clamp(value,0,30); if(volume>0)restoreVolume=volume; if(persist)save(); }
    void toggleMute() { setVolume(volume==0?restoreVolume:0,true); }
    void togglePause() {
        synchronized(gate) { if(disabled){disabled=false;paused=false;}else paused=!paused; gate.notifyAll(); }
        listener.stateChanged(paused);save();
    }
    void next() { selectRelative(1); }
    void previous() { if(position>3000)seekFraction(0);else selectRelative(-1); }
    private void selectRelative(int step) {
        synchronized(gate) { if(tracks.isEmpty())return; selectLocked((index+step+tracks.size())%tracks.size()); }
        announce();save();
    }
    void select(int item) {
        synchronized(gate) { if(item<0 || item>=tracks.size())return;selectLocked(item); }
        announce();save();
    }
    private void selectLocked(int item) { index=item;position=0;requestedPosition=0;generation++;disabled=false;gate.notifyAll(); }
    void seekFraction(double fraction) {
        synchronized(gate) {
            if(tracks.isEmpty() || !Double.isFinite(fraction) || durations[index]<=0)return;
            requestedPosition=Math.max(0,Math.min(.9999,fraction))*durations[index];
            position=requestedPosition;generation++;disabled=false;gate.notifyAll();
        }
    }
    void setSuspended(boolean value) { synchronized(gate){suspended=value;gate.notifyAll();} }
    void stop() { synchronized(gate){stopping=true;gate.notifyAll();} }
    boolean isStopped() { return stopping; }

    private void announce() {
        listener.trackChanged(tracks.isEmpty()?null:tracks.get(index),tracks.isEmpty()?"Музыка не найдена":"");
    }
    private synchronized void save() {
        try {
            Properties p=new Properties();p.setProperty("volume",Integer.toString(volume));p.setProperty("paused",Boolean.toString(paused));
            if(!tracks.isEmpty())p.setProperty("track",tracks.get(index).getFileName().toString());
            Files.createDirectories(preferences.getParent());
            try(OutputStream output=Files.newOutputStream(preferences)){p.store(output,"Project Aftermath local music; volume 0..30 percent");}
        }catch(IOException ignored) { }
    }

    public void run() {
        for(int i=0;i<tracks.size() && !stopping;i++) {
            double duration=0;
            try(InputStream input=new BufferedInputStream(Files.newInputStream(tracks.get(i)))) {
                Bitstream stream=new Bitstream(input); Header header;
                while(!stopping && (header=stream.readFrame())!=null) { duration+=header.ms_per_frame();stream.closeFrame(); }
                stream.close();
            }catch(Exception ignored) { }
            synchronized(gate){durations[i]=duration;}
        }
        metadataReady=true;
        int failures=0;
        while(!stopping) {
            final int token, item; final double target;
            synchronized(gate){token=generation;item=index;target=requestedPosition;}
            try {
                if(!await(token,null))continue;
                play(tracks.get(item),token,target); failures=0;
            }catch(Exception failure) {
                if(stopping)break;
                System.err.println("[Project Aftermath music] "+failure.getClass().getSimpleName()+": "+failure.getMessage());
                if(++failures>=tracks.size()) { synchronized(gate){disabled=true;}failures=0;continue; }
            }
            synchronized(gate){if(!stopping && token==generation)selectLocked((index+1)%tracks.size());}
            announce();
        }
    }
    private boolean await(int token,AftermathSkinAgent.AudioOutput output) throws InterruptedException {
        synchronized(gate) {
            while(!stopping && token==generation && (paused || suspended || disabled)) {
                if(output!=null)output.pause();gate.wait();
            }
            if(stopping || token!=generation)return false;
            if(output!=null)output.resume();return true;
        }
    }
    private void play(Path file,int token,double target) throws Exception {
        AftermathSkinAgent.AudioOutput output=new AftermathSkinAgent.AudioOutput();
        Bitstream stream=null;boolean decoded=false;double elapsed=0;
        try(InputStream input=new BufferedInputStream(Files.newInputStream(file))) {
            stream=new Bitstream(input);Decoder decoder=new Decoder();
            while(await(token,output)) {
                Header header=stream.readFrame();if(header==null)break;
                try {
                    SampleBuffer samples=(SampleBuffer)decoder.decodeFrame(header,stream);
                    double frameTime=1000d*samples.getBufferLength()/samples.getChannelCount()/samples.getSampleFrequency();
                    elapsed+=frameTime;
                    if(elapsed>=target) {
                        output.write(samples,volume/100f);decoded=true;
                        synchronized(gate){if(token==generation)position=Math.min(elapsed,durations[index]>0?durations[index]:elapsed);}
                    }
                }finally{stream.closeFrame();}
            }
            if(!decoded && token==generation && !stopping)throw new IOException("No decoded audio frames");
            if(token==generation && !stopping)output.finish();
        }finally{output.close();if(stream!=null)stream.close();}
    }

    private static int clamp(int n,int low,int high){return Math.max(low,Math.min(high,n));}
    static String[] names(Path file) {
        String text=file.getFileName().toString().replaceFirst("(?i)\\.mp3$","").replaceFirst("_\\d{7,}$","").replace("_-_"," - ").replace('_',' ');
        int split=text.indexOf(" - ");if(split<0)return new String[]{text,""};
        String first=text.substring(0,split).trim(),second=text.substring(split+3).trim();
        return first.equalsIgnoreCase("SKWLKR")?new String[]{second,first}:new String[]{first,second};
    }
    static final class State {
        final int index,count,volume;
        final String title,artist;
        final double position,duration;
        final boolean paused,suspended,unavailable,metadataReady;
        State(int index,int count,String title,String artist,double position,double duration,int volume,boolean paused,boolean suspended,boolean unavailable,boolean metadataReady) {
            this.index=index;this.count=count;this.title=title;this.artist=artist;this.position=position;this.duration=duration;
            this.volume=volume;this.paused=paused;this.suspended=suspended;this.unavailable=unavailable;this.metadataReady=metadataReady;
        }
        boolean playing(){return count>0 && !paused && !suspended && !unavailable;}
    }
}
