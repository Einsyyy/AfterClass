package com.afterclass.components;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.net.URL;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Background music plus cached UI / quiz sound effects. */
public class AudioManager {

    private static volatile AudioManager shared;

    private MediaPlayer musicPlayer;

    private double musicVolume = 0.35;
    private boolean musicMuted = false;

    private boolean sfxEnabled = true;
    private double sfxVolume = 0.55;

    private final Map<String, AudioClip> clips = new ConcurrentHashMap<>();

    public AudioManager(String resourcePath) {
        shared = this;
        initMusic(resourcePath);
        registerClip("correct", "/com/afterclass/audio/CORRECT.mp3");
        registerClip("wrong", "/com/afterclass/audio/WRONG.mp3");
        registerClip("timer", "/com/afterclass/audio/TIMER.mp3");
    }

    public static AudioManager shared() {
        return shared;
    }

  // —— Background music ——

    private void initMusic(String resourcePath) {
        URL musicUrl = getClass().getResource(resourcePath);
        if (musicUrl == null) {
            System.err.println("Music file not found: " + resourcePath);
            return;
        }
        Media music = new Media(musicUrl.toExternalForm());
        musicPlayer = new MediaPlayer(music);
        musicPlayer.setCycleCount(MediaPlayer.INDEFINITE);
        musicPlayer.setVolume(musicVolume);
        musicPlayer.setOnError(() ->
                System.err.println("Audio error: " + musicPlayer.getError()));
    }

    public void play() {
        if (musicPlayer != null) {
            musicPlayer.play();
        }
    }

    public void pause() {
        if (musicPlayer != null) {
            musicPlayer.pause();
        }
    }

    public void stop() {
        if (musicPlayer != null) {
            musicPlayer.stop();
        }
    }

    public void setVolume(double newVolume) {
        musicVolume = Math.max(0.0, Math.min(1.0, newVolume));
        updateMusicVolume();
    }

    public double getVolume() {
        return musicVolume;
    }

    public void setMuted(boolean muted) {
        this.musicMuted = muted;
        updateMusicVolume();
    }

    public boolean isMuted() {
        return musicMuted;
    }

    private void updateMusicVolume() {
        if (musicPlayer != null) {
            musicPlayer.setVolume(musicMuted ? 0 : musicVolume);
        }
    }

    public void dispose() {
        if (musicPlayer != null) {
            musicPlayer.stop();
            musicPlayer.dispose();
            musicPlayer = null;
        }
        clips.clear();
        if (shared == this) {
            shared = null;
        }
    }

  // —— Sound effects ——

    public boolean isSfxEnabled() {
        return sfxEnabled;
    }

    public void setSfxEnabled(boolean sfxEnabled) {
        this.sfxEnabled = sfxEnabled;
    }

    public double getSfxVolume() {
        return sfxVolume;
    }

    public void setSfxVolume(double sfxVolume) {
        this.sfxVolume = Math.max(0.0, Math.min(1.0, sfxVolume));
    }

    public void playCorrectAnswer() {
        playClip("correct");
    }

    public void playIncorrectAnswer() {
        playClip("wrong");
    }

    public void playTimerTick() {
        playClip("timer");
    }

    public void playNavigation() {
        playSyntheticUi(520, 0.18, 140);
    }

    public void playButtonClick() {
        playSyntheticUi(380, 0.14, 90);
    }

    public void playQuizComplete() {
        playSyntheticUi(620, 0.22, 200);
    }

    public void playLoginSuccess() {
        playSyntheticUi(480, 0.2, 160);
    }

    public void playPurchaseSuccess() {
        playClip("correct", sfxVolume * 0.85);
    }

    public void playItemEquip() {
        playButtonClick();
    }

    public void playLevelUp() {
        playSyntheticUi(700, 0.24, 260);
    }

    private void registerClip(String key, String classpath) {
        try {
            URL url = getClass().getResource(classpath);
            if (url == null) {
                System.err.println("SFX not found: " + classpath);
                return;
            }
            AudioClip clip = new AudioClip(url.toExternalForm());
            clips.put(key, clip);
        } catch (Exception ex) {
            System.err.println("SFX load failed (" + classpath + "): " + ex.getMessage());
        }
    }

    private void playClip(String key) {
        playClip(key, sfxVolume);
    }

    private void playClip(String key, double volume) {
        if (!sfxEnabled) {
            return;
        }
        AudioClip clip = clips.get(key);
        if (clip == null) {
            return;
        }
        try {
            clip.stop();
            clip.setVolume(Math.max(0, Math.min(1, volume)));
            clip.play();
        } catch (Exception ex) {
            System.err.println("SFX play failed (" + key + "): " + ex.getMessage());
        }
    }

    private void playSyntheticUi(double baseHz, double amplitude, int durationMs) {
        if (!sfxEnabled) {
            return;
        }
        Thread worker = new Thread(() -> {
            try {
                float sampleRate = 44100f;
                int sampleCount = (int) (sampleRate * durationMs / 1000f);
                byte[] pcm = new byte[sampleCount * 2];
                for (int i = 0; i < sampleCount; i++) {
                    double time = i / sampleRate;
                    double attack = Math.min(1.0, i / (sampleRate * 0.03));
                    double release = Math.min(1.0, (sampleCount - i) / (sampleRate * 0.08));
                    double envelope = attack * release;
                    double frequency = baseHz + time * 120;
                    double sample = Math.sin(2 * Math.PI * frequency * time) * envelope * amplitude;
                    short value = (short) (sample * 32767);
                    pcm[2 * i] = (byte) (value & 0xff);
                    pcm[2 * i + 1] = (byte) ((value >> 8) & 0xff);
                }
                AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
                Clip clip = AudioSystem.getClip();
                clip.open(format, pcm, 0, pcm.length);
                if (clip.isControlSupported(javax.sound.sampled.FloatControl.Type.MASTER_GAIN)) {
                    javax.sound.sampled.FloatControl gain = (javax.sound.sampled.FloatControl)
                            clip.getControl(javax.sound.sampled.FloatControl.Type.MASTER_GAIN);
                    float db = (float) (20 * Math.log10(Math.max(0.001, sfxVolume)));
                    gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
                }
                clip.start();
            } catch (Exception ignored) {
                // Optional when audio hardware is unavailable.
            }
        }, "afterclass-ui-sfx");
        worker.setDaemon(true);
        worker.start();
    }
}