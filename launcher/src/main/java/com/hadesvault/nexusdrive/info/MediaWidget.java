/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.app.ActivityOptions;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Outline;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetState;

/** Title, artist, cover and three buttons for what is playing now. */
final class MediaWidget extends Panel {
    private static final int COVER_DP = 160;

    private MediaLink link;
    private Content view;
    private Cancel coverWork = Cancel.NONE;
    /** The song whose cover, or missing cover, is on the screen; null: draw it again in any case. */
    private String coverOf;
    /** So that the cover is not scaled again for each change of the play state. */
    private int coverEdition;

    @Override
    View content(Context c) {
        view = new Content(c);
        coverOf = null;
        fill();
        return view;
    }

    @Override
    void start() {
        link = new MediaLink(core().app(), host, this::update);
        // After a fault in the first answer this widget has been hidden already.
        if (link.start() || !visible) return;
        link = null;
        say(WidgetState.Status.NEEDS_SETUP, "no_access", R.string.info_media_access, R.string.info_set_up,
                () -> host.openSettings(InfoModule.MEDIA_SECTION));
    }

    @Override
    void stop() {
        if (link != null) link.stop();
        link = null;
        coverWork.cancel();
        coverOf = null;
    }

    private void update() {
        if (!visible || link == null) return;
        if (!link.active()) {
            say(WidgetState.Status.WAITING, "no_session", R.string.info_media_none, R.string.info_media_play,
                    () -> {
                        if (link != null) link.resumeLast();
                    });
            return;
        }
        if (!live(WidgetState.Status.OK, "")) fill();
    }

    private void fill() {
        if (link == null || view == null || !link.active()) return;
        MediaMetadata m = link.metadata();
        String title = link.title();
        String artist = link.artist();
        view.set(title.isEmpty() ? host.context().getString(R.string.info_media_untitled) : title, artist,
                link.playing());
        Bitmap cover = m == null ? null : cover(m);
        String song = link.packageName() + "\n" + title + "\n" + artist + "\n" + (cover != null);
        boolean same = song.equals(coverOf);
        if (same && link.edition() == coverEdition) return;
        coverOf = song;
        coverEdition = link.edition();
        coverWork.cancel();
        Content target = view;
        // A newer cover of the same song replaces the old one without a gap.
        if (!same) target.cover(null);
        if (cover == null) return;
        int max = Ui.dp(host.context(), COVER_DP);
        coverWork = core().exec().load(() -> scale(cover, max), target::cover, e -> { });
    }

    private static Bitmap cover(MediaMetadata m) {
        Bitmap b = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_ART);
        if (b == null) b = m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON);
        return b;
    }

    private static Bitmap scale(Bitmap b, int max) {
        int[] size = MediaPick.coverSize(b.getWidth(), b.getHeight(), max);
        return size[0] == 0 ? null : Bitmap.createScaledBitmap(b, size[0], size[1], true);
    }

    private void openPlayer() {
        if (link == null || !link.active()) return;
        MediaController c = link.controller();
        Intent i = host.context().getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (i != null && host.start(i)) return;
        PendingIntent screen = c.getSessionActivity();
        if (screen == null) return;
        try {
            send(screen);
        } catch (PendingIntent.CanceledException e) {
            // The player has withdrawn its screen; there is nothing else to open.
        }
    }

    private void send(PendingIntent screen) throws PendingIntent.CanceledException {
        if (Build.VERSION.SDK_INT < 34) {
            screen.send();
            return;
        }
        // From Android 14 on the app in front must say that the other one may use its right to open a screen.
        ActivityOptions o = ActivityOptions.makeBasic();
        o.setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
        screen.send(host.context(), 0, null, null, null, null, o.toBundle());
    }

    /** For the settings page too. */
    static Intent accessSettings() {
        return new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
    }

    @Override
    public void destroy() {
        super.destroy();
        view = null;
    }

    /**
     * Cover at the left if the card is wide enough, texts, and the buttons below. In the narrow place of the weather: the
     * title, and below it the cover and one button.
     */
    final class Content extends LinearLayout {
        private static final int NARROW_DP = 260;
        private static final int SMALL_DP = 50;
        private final ImageView cover;
        /** The cover in a narrow card. */
        private final ImageView small;
        private final View previous;
        private final View next;
        private final TextView title;
        private final TextView artist;
        private final ImageView play;
        private final LinearLayout top;
        private boolean playing;
        private boolean hasArtist;
        private boolean roomForArtist = true;

        Content(Context c) {
            super(c);
            setOrientation(VERTICAL);
            int gap = Ui.dp(c, Ui.GAP);

            top = new LinearLayout(c);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.setPadding(gap, gap / 2, gap, 0);
            cover = picture(c);
            top.addView(cover, new LayoutParams(0, 0));

            LinearLayout texts = new LinearLayout(c);
            texts.setOrientation(VERTICAL);
            title = line(c, palette.text, 20);
            artist = line(c, palette.textDim, Ui.TEXT_MIN);
            texts.addView(title);
            texts.addView(artist);
            top.addView(texts, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            top.setOnClickListener(v -> openPlayer());
            addView(top, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

            LinearLayout buttons = new LinearLayout(c);
            buttons.setGravity(Gravity.CENTER);
            LayoutParams each = new LayoutParams(0, Ui.dp(c, Ui.TOUCH), 1);
            small = picture(c);
            small.setOnClickListener(v -> openPlayer());
            LayoutParams square = new LayoutParams(Ui.dp(c, SMALL_DP), Ui.dp(c, SMALL_DP));
            square.leftMargin = gap;
            buttons.addView(small, square);
            previous = Ui.iconButton(c, palette, R.drawable.info_previous, c.getString(R.string.info_media_previous), () -> {
                if (link != null) link.previous();
            });
            buttons.addView(previous, each);
            play = Ui.iconButton(c, palette, R.drawable.info_play, c.getString(R.string.info_media_play), () -> {
                if (link != null) link.toggle();
            });
            play.setImageTintList(ColorStateList.valueOf(palette.accentText));
            buttons.addView(play, each);
            next = Ui.iconButton(c, palette, R.drawable.info_next, c.getString(R.string.info_media_next), () -> {
                if (link != null) link.next();
            });
            buttons.addView(next, each);
            addView(buttons, new LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            cover(null);
        }

        private ImageView picture(Context c) {
            ImageView v = new ImageView(c);
            v.setScaleType(ImageView.ScaleType.CENTER_CROP);
            v.setClipToOutline(true);
            v.setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View view, Outline o) {
                    o.setRoundRect(0, 0, view.getWidth(), view.getHeight(), Ui.dp(view.getContext(), 8));
                }
            });
            return v;
        }

        private TextView line(Context c, int color, int sp) {
            TextView t = Ui.text(c, color, sp);
            t.setSingleLine(true);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setIncludeFontPadding(false);
            return t;
        }

        void set(String titleText, String artistText, boolean nowPlaying) {
            if (!TextUtils.equals(title.getText(), titleText)) title.setText(titleText);
            if (!TextUtils.equals(artist.getText(), artistText)) artist.setText(artistText);
            hasArtist = !artistText.isEmpty();
            showArtist();
            if (nowPlaying == playing) return;
            playing = nowPlaying;
            play.setImageResource(nowPlaying ? R.drawable.info_pause : R.drawable.info_play);
            play.setContentDescription(getContext().getString(
                    nowPlaying ? R.string.info_media_pause : R.string.info_media_play));
        }

        private void showArtist() {
            int wanted = hasArtist && roomForArtist ? VISIBLE : GONE;
            if (artist.getVisibility() != wanted) artist.setVisibility(wanted);
        }

        private int high(TextView t) {
            return t.getPaint().getFontMetricsInt(null);
        }

        void cover(Bitmap b) {
            cover(cover, b);
            cover(small, b);
        }

        private void cover(ImageView v, Bitmap b) {
            if (b == null) {
                v.setScaleType(ImageView.ScaleType.CENTER);
                v.setImageResource(R.drawable.info_media);
                v.setImageTintList(ColorStateList.valueOf(palette.textDim));
                v.setBackgroundColor(palette.raised);
            } else {
                v.setScaleType(ImageView.ScaleType.CENTER_CROP);
                v.setImageTintList(null);
                v.setImageBitmap(b);
                v.setBackground(null);
            }
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int w = MeasureSpec.getSize(widthSpec);
            int h = MeasureSpec.getSize(heightSpec) - Ui.dp(getContext(), Ui.TOUCH + Ui.GAP);
            // The buttons keep their size in a low card; there the title stands alone.
            int gap = Ui.dp(getContext(), Ui.GAP);
            boolean narrow = w < Ui.dp(getContext(), NARROW_DP);
            title.setTextSize(narrow ? 18 : 20);
            int texts = MeasureSpec.getSize(heightSpec) - Ui.dp(getContext(), Ui.TOUCH);
            // A narrow card has no artist, and cuts most titles after two words: with room, a second line.
            boolean two = narrow && texts >= 2 * high(title) + gap;
            if (title.getMaxLines() != (two ? 2 : 1)) {
                title.setSingleLine(!two);
                title.setMaxLines(two ? 2 : 1);
            }
            int below = two ? Math.min(gap * 2 / 3, texts - 2 * high(title) - gap / 4) : 0;
            if (getPaddingBottom() != below) setPadding(0, 0, 0, below);
            texts -= below;
            int above = Math.max(0, Math.min(gap / 2, texts - (two ? 2 : 1) * high(title)));
            ArtTile.see(previous, !narrow);
            ArtTile.see(next, !narrow);
            ArtTile.see(small, narrow && w >= Ui.dp(getContext(), SMALL_DP + Ui.TOUCH + 2 * Ui.GAP));
            roomForArtist = !narrow && texts - above >= high(title) + high(artist);
            showArtist();
            if (top.getPaddingTop() != above) top.setPadding(gap, above, gap, 0);
            int size = narrow ? 0
                    : Math.max(0, Math.min(Math.min(h, w * 2 / 5), Ui.dp(getContext(), COVER_DP)));
            LayoutParams lp = (LayoutParams) cover.getLayoutParams();
            if (lp.width != size) {
                lp.width = size;
                lp.height = size;
                lp.rightMargin = size == 0 ? 0 : Ui.dp(getContext(), Ui.GAP);
                cover.setLayoutParams(lp);
            }
            super.onMeasure(widthSpec, heightSpec);
        }
    }
}
