/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.ComponentName;
import android.content.Context;
import android.media.AudioManager;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;

import com.hadesvault.nexusdrive.core.Guard;

import java.util.ArrayList;
import java.util.List;

/** Follows the active media sessions while the widget is visible. Main thread only. */
final class MediaLink {
    private static final int MAX_SESSIONS = 6;
    /** What title() and artist() look at. */
    private static final String[] WORDS = {MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE,
            MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST,
            MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE, MediaMetadata.METADATA_KEY_ALBUM};

    private final Context app;
    private final Guard guard;
    private final Runnable changed;
    /** Only sessions of this app count; null for all. */
    private final String only;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final MediaSessionManager manager;
    private final ComponentName access;
    private final List<Followed> followed = new ArrayList<>();
    private final MediaSessionManager.OnActiveSessionsChangedListener sessions = list -> guarded(() -> follow(list));
    private boolean listening;
    private Followed current;
    private MediaSession.Token shown;
    private int edition;

    /** @param guard gets the faults of all callbacks: they work with data of other apps */
    MediaLink(Context app, Guard guard, Runnable changed) {
        this(app, guard, changed, null);
    }

    /** @param only package name of the one app that is wanted, or null for all */
    MediaLink(Context app, Guard guard, Runnable changed, String only) {
        this.only = only;
        this.app = app;
        this.guard = guard;
        this.changed = changed;
        manager = (MediaSessionManager) app.getSystemService(Context.MEDIA_SESSION_SERVICE);
        access = new ComponentName(app, MediaAccessService.class);
    }

    /** True when the user has given notification access; Android itself is asked. */
    static boolean allowed(Context c) {
        MediaSessionManager m = (MediaSessionManager) c.getSystemService(Context.MEDIA_SESSION_SERVICE);
        if (m == null) return false;
        try {
            m.getActiveSessions(new ComponentName(c, MediaAccessService.class));
            return true;
        } catch (SecurityException e) {
            return false;
        }
    }

    /** Returns false when the access is missing. */
    boolean start() {
        if (manager == null) return false;
        try {
            manager.addOnActiveSessionsChangedListener(sessions, access, handler);
            listening = true;
            follow(manager.getActiveSessions(access));
            return true;
        } catch (SecurityException e) {
            stop();
            return false;
        }
    }

    void stop() {
        if (listening) manager.removeOnActiveSessionsChangedListener(sessions);
        listening = false;
        drop();
        current = null;
    }

    boolean active() {
        return current != null;
    }

    boolean playing() {
        return current != null && MediaPick.playing(current.state());
    }

    MediaMetadata metadata() {
        return current == null ? null : current.metadata();
    }

    /** Title of the song, or "". */
    String title() {
        MediaMetadata m = metadata();
        return m == null ? "" : MediaPick.text(m.getText(MediaMetadata.METADATA_KEY_TITLE),
                m.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE));
    }

    String artist() {
        MediaMetadata m = metadata();
        return m == null ? "" : MediaPick.text(m.getText(MediaMetadata.METADATA_KEY_ARTIST),
                m.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST),
                m.getText(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE), m.getText(MediaMetadata.METADATA_KEY_ALBUM));
    }

    /**
     * Changes whenever the player has published new facts, also for the same song: some send the right cover later.
     * The picture itself cannot be compared, because Android hands over a new copy each time.
     */
    int edition() {
        return edition;
    }

    String packageName() {
        return current == null ? null : current.controller.getPackageName();
    }

    MediaController controller() {
        return current == null ? null : current.controller;
    }

    void previous() {
        if (current != null) current.controller.getTransportControls().skipToPrevious();
    }

    void next() {
        if (current != null) current.controller.getTransportControls().skipToNext();
    }

    void toggle() {
        if (current == null) return;
        if (playing(current.controller)) current.controller.getTransportControls().pause();
        else current.controller.getTransportControls().play();
    }

    /** Asks the player that was used last to go on, as the button of a headset does. */
    void resumeLast() {
        AudioManager audio = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        if (audio == null) return;
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY));
        audio.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY));
    }

    private void guarded(Runnable work) {
        guard.guard(work).run();
    }

    private void follow(List<MediaController> list) {
        // A call that was already on its way when stop() came.
        if (!listening) return;
        drop();
        if (list != null) {
            for (MediaController c : list) {
                if (followed.size() == MAX_SESSIONS) break;
                if (only != null && !only.equals(c.getPackageName())) continue;
                followed.add(new Followed(c));
            }
        }
        choose();
    }

    private void drop() {
        for (Followed f : followed) f.controller.unregisterCallback(f);
        followed.clear();
    }

    private void choose() {
        List<Integer> states = new ArrayList<>();
        int before = -1;
        for (int i = 0; i < followed.size(); i++) {
            MediaController c = followed.get(i).controller;
            states.add(followed.get(i).state());
            if (c.getSessionToken().equals(shown)) before = i;
        }
        int i = MediaPick.choose(states, before);
        Followed chosen = i < 0 ? null : followed.get(i);
        if (chosen != current) {
            // Only the shown one keeps its facts in memory.
            if (current != null) current.forget();
            current = chosen;
            edition++;
        }
        shown = current == null ? null : current.controller.getSessionToken();
        changed.run();
    }

    private static boolean playing(MediaController c) {
        PlaybackState s = c.getPlaybackState();
        return s != null && MediaPick.playing(s.getState());
    }

    private static int code(PlaybackState s) {
        return s == null ? PlaybackState.STATE_NONE : s.getState();
    }

    /** For one app only the words are shown, so its cover is not kept: it may be some megabytes large. */
    private MediaMetadata kept(MediaMetadata m) {
        if (only == null || m == null) return m;
        MediaMetadata.Builder b = new MediaMetadata.Builder();
        for (String key : WORDS) {
            CharSequence text = m.getText(key);
            if (text != null) b.putText(key, text);
        }
        return b.build();
    }

    private final class Followed extends MediaController.Callback {
        final MediaController controller;
        private MediaMetadata metadata;
        private boolean known;
        private int state;
        private boolean stateKnown;

        Followed(MediaController controller) {
            this.controller = controller;
            controller.registerCallback(this, handler);
        }

        /** Asked for only once: each question brings a new copy of the cover from the other app. */
        MediaMetadata metadata() {
            if (!known) metadata = kept(controller.getMetadata());
            known = true;
            return metadata;
        }

        /** Asked for only once too; after that each change is told. */
        int state() {
            if (!stateKnown) state = code(controller.getPlaybackState());
            stateKnown = true;
            return state;
        }

        void forget() {
            metadata = null;
            known = false;
        }

        @Override
        public void onPlaybackStateChanged(PlaybackState now) {
            // Many players tell their position each second. Only play and pause are shown.
            int next = code(now);
            if (stateKnown && next == state) return;
            state = next;
            stateKnown = true;
            guarded(() -> {
                if (followed.contains(this)) choose();
            });
        }

        @Override
        public void onMetadataChanged(MediaMetadata now) {
            if (this != current) return;
            metadata = kept(now);
            known = true;
            edition++;
            guarded(changed);
        }

        @Override
        public void onSessionDestroyed() {
            if (!followed.remove(this)) return;
            controller.unregisterCallback(this);
            guarded(MediaLink.this::choose);
        }
    }
}
