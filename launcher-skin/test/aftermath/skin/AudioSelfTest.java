package aftermath.skin;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;

/** Tests actual MP3 decoding and PCM gain without opening a sound device. */
public final class AudioSelfTest {
    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Music directory required");
        List<Path> tracks;
        try (Stream<Path> files = Files.list(Paths.get(args[0]))) {
            tracks = files.filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)
                    .endsWith(".mp3")).collect(Collectors.toList());
        }
        if (tracks.isEmpty()) throw new AssertionError("No supplied MP3 tracks");
        short[] limits = {Short.MIN_VALUE, -20000, -1, 0, 1, 20000, Short.MAX_VALUE};
        byte[] muted = new byte[limits.length * 2];
        AftermathSkinAgent.scalePcm(limits, limits.length, 0.0f, muted);
        for (byte value : muted) if (value != 0) throw new AssertionError("Mute produces nonzero PCM");
        byte[] capped = new byte[limits.length * 2];
        AftermathSkinAgent.scalePcm(limits, limits.length, 1.0f, capped);
        for (int i = 0; i < limits.length; i++) {
            if (Math.abs(unpack(capped, i)) > 9831) throw new AssertionError("30% cap exceeded");
        }
        for (Path file : tracks) {
            double sourcePower = 0;
            double quietPower = 0;
            int frames = 0;
            try (InputStream input = new BufferedInputStream(Files.newInputStream(file))) {
                Bitstream stream = new Bitstream(input);
                Decoder decoder = new Decoder();
                Header header;
                while (frames < 200 && (header = stream.readFrame()) != null) {
                    SampleBuffer samples = (SampleBuffer) decoder.decodeFrame(header, stream);
                    short[] pcm = samples.getBuffer();
                    int length = samples.getBufferLength();
                    byte[] scaled = new byte[length * 2];
                    AftermathSkinAgent.scalePcm(pcm, length, 0.12f, scaled);
                    for (int i = 0; i < length; i++) {
                        double original = pcm[i];
                        double quiet = unpack(scaled, i);
                        sourcePower += original * original;
                        quietPower += quiet * quiet;
                    }
                    frames++;
                    stream.closeFrame();
                }
                stream.close();
            }
            double ratio = Math.sqrt(quietPower / sourcePower);
            if (frames == 0 || Double.isNaN(ratio) || Math.abs(ratio - 0.12) > 0.001)
                throw new AssertionError("Unexpected attenuation " + ratio + " for " + file);
            System.out.printf(Locale.ROOT, "PASS %s: %d MP3 frames, PCM RMS gain %.5f%n",
                    file.getFileName(), frames, ratio);
        }
        System.out.println("PASS mute and maximum 30% PCM gain; no sound device used");
    }

    private static short unpack(byte[] pcm, int sample) {
        return (short) ((pcm[sample * 2] & 255) | (pcm[sample * 2 + 1] << 8));
    }
}
