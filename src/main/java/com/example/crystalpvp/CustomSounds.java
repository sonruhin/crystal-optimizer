package com.example.crystalpvp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.JOrbisAudioStream;
import net.minecraft.sounds.SoundSource;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * User supplied sound files (.ogg / .wav) in config/crystalpvp/sounds.
 * Played with Java Sound so Minecraft's own audio engine is not touched.
 */
public final class CustomSounds {
    private CustomSounds() {}

    private record Decoded(AudioFormat format, byte[] pcm, long modified) {}

    private static final Map<String, Decoded> CACHE = new HashMap<>();
    private static final AtomicInteger PLAYING = new AtomicInteger();
    private static final int MAX_PLAYING = 8;

    public static Path folder() {
        Path p = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("crystalpvp").resolve("sounds");
        try { Files.createDirectories(p); } catch (Exception ignored) {}
        return p;
    }

    public static List<String> listFiles() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(folder())) {
            s.filter(Files::isRegularFile).map(f -> f.getFileName().toString())
             .filter(n -> n.toLowerCase().endsWith(".ogg") || n.toLowerCase().endsWith(".wav"))
             .sorted(String.CASE_INSENSITIVE_ORDER).forEach(out::add);
        } catch (Exception ignored) {}
        return out;
    }

    /** Copies a dropped file into the sounds folder. @return the stored file name or null */
    public static String importFile(Path src) {
        try {
            String n = src.getFileName().toString();
            String l = n.toLowerCase();
            if (!(l.endsWith(".ogg") || l.endsWith(".wav"))) return null;
            Path dst = folder().resolve(n);
            if (!dst.equals(src)) Files.copy(src, dst, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            CACHE.remove(n);
            return n;
        } catch (Exception e) {
            CrystalPvpClient.LOGGER.warn("Could not import sound {}", src, e);
            return null;
        }
    }

    private static Decoded load(String name) throws Exception {
        Path p = folder().resolve(name);
        if (!Files.isRegularFile(p)) return null;
        long mod = Files.getLastModifiedTime(p).toMillis();
        Decoded d = CACHE.get(name);
        if (d != null && d.modified == mod) return d;

        if (name.toLowerCase().endsWith(".ogg")) {
            try (InputStream in = new BufferedInputStream(Files.newInputStream(p));
                 JOrbisAudioStream ogg = new JOrbisAudioStream(in)) {
                AudioFormat fmt = ogg.getFormat();
                ByteBuffer bb = ogg.readAll();
                byte[] pcm = new byte[bb.remaining()];
                bb.get(pcm);
                d = new Decoded(fmt, pcm, mod);
            }
        } else {
            try (AudioInputStream raw = AudioSystem.getAudioInputStream(p.toFile())) {
                AudioFormat src = raw.getFormat();
                AudioFormat target = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, src.getSampleRate(), 16,
                        src.getChannels(), src.getChannels() * 2, src.getSampleRate(), false);
                try (AudioInputStream conv = AudioSystem.getAudioInputStream(target, raw)) {
                    d = new Decoded(target, conv.readAllBytes(), mod);
                }
            }
        }
        CACHE.put(name, d);
        return d;
    }

    /** Plays the configured custom file. @return true if a custom sound was started (vanilla one should be cancelled) */
    public static boolean tryPlay(PvpConfig.SoundSetting s, double x, double y, double z, float range) {
        if (s.file == null || s.file.isEmpty()) return false;
        Minecraft mc = Minecraft.getInstance();
        float dist = 0f;
        if (mc.player != null && range > 0f) {
            double dx = mc.player.getX() - x, dy = mc.player.getY() - y, dz = mc.player.getZ() - z;
            dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        float atten = range > 0f ? Math.max(0f, 1f - dist / range) : 1f;
        return play(s, atten);
    }

    public static boolean play(PvpConfig.SoundSetting s, float attenuation) {
        try {
            Decoded d = load(s.file);
            if (d == null) return false;                       // file vanished: fall back to vanilla
            if (PLAYING.get() >= MAX_PLAYING) return true;     // drop, but do not play vanilla on top
            Minecraft mc = Minecraft.getInstance();
            float master = mc.options.getFinalSoundSourceVolume(SoundSource.MASTER);
            float gain = (s.volume / 100f) * master * attenuation;
            if (gain <= 0.001f) return true;

            Clip clip = AudioSystem.getClip();
            clip.open(d.format, d.pcm, 0, d.pcm.length);
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl c = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                float db = (float) (20.0 * Math.log10(gain));
                c.setValue(Math.max(c.getMinimum(), Math.min(c.getMaximum(), db)));
            }
            PLAYING.incrementAndGet();
            clip.addLineListener(ev -> {
                if (ev.getType() == LineEvent.Type.STOP || ev.getType() == LineEvent.Type.CLOSE) {
                    if (clip.isOpen()) { clip.close(); PLAYING.decrementAndGet(); }
                }
            });
            clip.start();
            return true;
        } catch (Throwable t) {
            CrystalPvpClient.LOGGER.warn("Custom sound failed ({}), using the vanilla sound", s.file, t);
            return false;
        }
    }
}
