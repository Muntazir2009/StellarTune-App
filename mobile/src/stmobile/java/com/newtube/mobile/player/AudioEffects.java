package com.newtube.mobile.player;

import android.content.Context;
import android.content.Intent;
import android.media.AudioManager;
import android.media.audiofx.AudioEffect;
import android.media.audiofx.LoudnessEnhancer;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.mylogger.Log;

/** MEETUBE(issue #177): optional effects on the main player's session; failures never stop audio. */
public final class AudioEffects {
    private static final String TAG = AudioEffects.class.getSimpleName();
    @Nullable private static AudioEffects sCurrent;

    private final Context mContext;
    @Nullable private LoudnessEnhancer mEnhancer;
    private int mSessionId;
    /** MEETUBE(issue #653): everything plays boosted; 1 is the untouched sound. */
    static final float FULL_VOLUME = com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.VideoStateController.FULL_VOLUME;
    private float mVolume = FULL_VOLUME;
    /** MEETUNE(crossfade, issue #444): the fade over {@link #mVolume}; the boost fades with it. */
    private float mFade = 1f;
    /** MEETUBE(issue #485): the audio session every main player of this process plays on. */
    private static int sSharedSessionId;

    AudioEffects(Context context) {
        mContext = context.getApplicationContext();
        mVolume = com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.VideoStateController.fullVolume(mContext);
        sCurrent = this;
    }

    void attach(int sessionId) {
        if (mSessionId == sessionId) {
            return;
        }
        releaseEffects();
        announce(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION, mSessionId);
        mSessionId = sessionId;
        if (sessionId <= 0) {
            return; // Never attach effects to the deprecated global output session (0).
        }
        announce(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION, sessionId);
        // STELLARTUNE(system EQ removed): only the volume boost attaches here; StellarTune's own
        // equalizer runs in the player's audio sink (Media3PlayerInitializer).
        setVolume(mVolume);
        com.liskovsoft.smartyoutubetv2.common.misc.NetPath.log("audio-fx session=" + sessionId
                + " boost=" + (mEnhancer != null));
    }

    void setVolume(float volume) {
        mVolume = volume;
        applyBoost();
    }

    /**
     * MEETUNE(crossfade, issue #444): the player's own volume goes in BEFORE the boost's limiter, so
     * boosted, a song faded to a third still came out as loud: the fade has to take the boost down too.
     */
    void setFade(float fade) {
        mFade = fade;
        applyBoost();
    }

    /** What the enhancer was last set to, its switch in the sign: each set is a binder call to the
     * audio server, which held the main thread ~185 ms while it built a track, and the fade ramp
     * sets it every 16 ms. */
    private int mBoostMb = -1;

    private void applyBoost() {
        if (mEnhancer == null && mSessionId > 0 && boosts(mVolume)) {
            try {
                mEnhancer = new LoudnessEnhancer(mSessionId);
                mBoostMb = -1; // a new effect: the next apply sets it
            } catch (RuntimeException e) {
                Log.w(TAG, "Volume boost unavailable: " + e);
            }
        }
        if (mEnhancer != null) {
            int mb = boostMb(mVolume * mFade);
            int key = boosts(mVolume) ? mb : -2 - mb;
            if (key == mBoostMb) return;
            mBoostMb = key;
            try {
                // MEETUBE(issue #272): +10 dB per doubling (2 = +10 dB), what the ear hears as twice as loud;
                // the amplitude's +6 dB was hardly heard once the effect's limiter met loud music.
                mEnhancer.setTargetGain(boostMb(mVolume * mFade));
                mEnhancer.setEnabled(boosts(mVolume));
            } catch (RuntimeException e) {
                Log.w(TAG, "Can't apply volume boost: " + e);
            }
        }
    }

    @androidx.annotation.VisibleForTesting
    static int boostMb(float volume) {
        return volume > 1f ? (int) Math.round(1000 * Math.log(volume) / Math.log(2)) : 0;
    }

    private static boolean boosts(float volume) {
        return boostMb(volume) > 0;
    }

    /** A session id of {@code player}'s own, known now: a new player's reads 0 until media3 makes one in the background. */
    private static int newSession(Context context, androidx.media3.exoplayer.ExoPlayer player) {
        AudioManager manager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
        int id = manager != null ? manager.generateAudioSessionId() : 0;
        if (id > 0) {
            useSession(player, id);
        }
        return Math.max(0, id);
    }

    /**
     * MEETUBE(issue #655): media3 1.10 makes a new player's own session on a background thread. Set
     * before that lands, ours was kept as the player's id while the renderers got media3's, so the
     * sound played on a session with no equalizer or boost on it. Set once media3's is in.
     */
    public static void useSession(androidx.media3.exoplayer.ExoPlayer player, int id) {
        if (player.getAudioSessionId() != androidx.media3.common.C.AUDIO_SESSION_ID_UNSET) {
            player.setAudioSessionId(id);
            return;
        }
        player.addListener(new androidx.media3.common.Player.Listener() {
            @Override
            public void onAudioSessionIdChanged(int generated) {
                player.removeListener(this);
                player.setAudioSessionId(id);
            }
        });
    }

    /**
     * MEETUBE(issue #655): the equalizer switched on before its session had any sound stayed off on
     * the phone (getEnabled() false, never processed); switched on again once the sound plays.
     */
    void onSoundStarted() {
        // STELLARTUNE(system EQ removed): nothing to re-enable on the session.
    }

    /** The main player's equalizer and boost on the player that goes on once the app is closed, until its release. */
    public static void follow(Context context, androidx.media3.exoplayer.ExoPlayer player) {
        int sessionId = sharedSessionId(context);
        if (sessionId <= 0) {
            return;
        }
        useSession(player, sessionId);
        AudioEffects effects = new AudioEffects(context);
        effects.attach(sessionId);
        player.addAnalyticsListener(new androidx.media3.exoplayer.analytics.AnalyticsListener() {
            @Override
            public void onIsPlayingChanged(@androidx.annotation.NonNull EventTime eventTime, boolean isPlaying) {
                if (isPlaying) {
                    effects.onSoundStarted();
                }
            }

            @Override
            public void onPlayerReleased(@androidx.annotation.NonNull EventTime eventTime) {
                effects.release();
            }
        });
    }

    /**
     * MEETUBE(issue #653): the same boost on a player of its own (Home's previews, the translated
     * voice, Android Auto), so all sound is equally loud. Call it before the player plays.
     */
    public static void boost(Context context, androidx.media3.exoplayer.ExoPlayer player) {
        if (!AudioPreferences.isVolumeBoostEnabled(context)) {
            return; // Volume boost off: as recorded, like the main player
        }
        int sessionId = newSession(context, player);
        if (sessionId <= 0) {
            return;
        }
        try {
            LoudnessEnhancer enhancer = new LoudnessEnhancer(sessionId);
            player.addAnalyticsListener(new androidx.media3.exoplayer.analytics.AnalyticsListener() {
                @Override
                public void onPlayerReleased(@androidx.annotation.NonNull EventTime eventTime) {
                    try {
                        enhancer.release();
                    } catch (RuntimeException e) {
                        Log.w(TAG, "Can't release volume boost: " + e);
                    }
                }
            });
            enhancer.setTargetGain(boostMb(FULL_VOLUME));
            enhancer.setEnabled(true);
        } catch (RuntimeException e) {
            Log.w(TAG, "Volume boost unavailable: " + e);
        }
    }

    void release() {
        if (sCurrent == this) {
            sCurrent = null;
        }
        releaseEffects();
        announce(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION, mSessionId);
        mSessionId = 0;
    }

    /**
     * MEETUBE(dolby-session): tells the phone's own effect engines (Dolby Atmos / Dolby Audio on the
     * phones that ship it, Wavelet, OEM sound modes) about the main player's session, so the system's
     * Dolby switch shapes MeeTube too, like it does Spotify and YT Music. Without it they never attach.
     */
    private void announce(String action, int sessionId) {
        if (sessionId <= 0 || sessionId == sSharedSessionId) {
            return; // the shared session is announced once and stays open (sharedSessionId)
        }
        send(mContext, action, sessionId);
    }

    /**
     * MEETUBE(issue #485): one session for every main player, opened to the phone's sound engine once.
     * The open broadcast is delivered late, so a fresh session per player had Xiaomi's headphone
     * effects (and Dolby) join after the sound started: a loud pop at the start of every video opened
     * by hand, never on autoplay (same player, same session). On this session they are already there.
     */
    static int sharedSessionId(Context context) {
        if (sSharedSessionId <= 0) {
            AudioManager manager = (AudioManager) context.getSystemService(Context.AUDIO_SERVICE);
            int id = manager != null ? manager.generateAudioSessionId() : 0;
            if (id > 0) {
                send(context.getApplicationContext(), AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION, id);
                sSharedSessionId = id;
            }
        }
        return sSharedSessionId;
    }

    private static void send(Context context, String action, int sessionId) {
        try {
            context.sendBroadcast(new Intent(action)
                    .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                    .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.getPackageName())
                    .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC));
        } catch (RuntimeException e) {
            Log.w(TAG, "Can't announce audio session: " + e);
        }
    }

    /**
     * The session the crossfade's tail (the outgoing song's ending) plays on: the main one, so one
     * equalizer, volume boost and phone Dolby shape both songs through the blend. With a boost each,
     * both songs came out at full scale and the phone added them up to twice what it can play: crackling.
     */
    static int tailSessionId() {
        AudioEffects current = sCurrent;
        return current != null ? current.mSessionId : 0; // 0: its own
    }

    private void releaseEffects() {
        if (mEnhancer != null) {
            try {
                mEnhancer.release();
            } catch (RuntimeException e) {
                Log.w(TAG, "Can't release volume boost: " + e);
            }
            mEnhancer = null;
        }
    }

}
