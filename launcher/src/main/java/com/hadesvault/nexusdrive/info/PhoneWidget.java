/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.info;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.hadesvault.nexusdrive.R;
import com.hadesvault.nexusdrive.core.Cancel;
import com.hadesvault.nexusdrive.core.Launch;
import com.hadesvault.nexusdrive.core.Retry;
import com.hadesvault.nexusdrive.core.Ui;
import com.hadesvault.nexusdrive.core.WidgetState;

/**
 * The way into the app of the player for CarPlay or Android Auto. Android does not let us show its picture here, so the whole
 * card opens it. It does not say whether a phone is connected: no player tells that in a way that we know to be right.
 * When notification access is given anyway, and this app plays something, its title and buttons stand below.
 */
final class PhoneWidget extends Panel implements MediaStrip.Buttons {
    /** The app as it was found. */
    private static final class Found {
        final ComponentName name;
        final CharSequence label;
        final Drawable icon;

        Found(ComponentName name, CharSequence label, Drawable icon) {
            this.name = name;
            this.label = label;
            this.icon = icon;
        }
    }

    /** What the settings say; null before the first look. */
    private String chosen;
    private Found app;
    private Card card;
    private MediaLink link;
    private Cancel loading = Cancel.NONE;
    private Retry again;

    @Override
    void start() {
        String now = core().settings().get(InfoKeys.PHONE_APP);
        if (!now.equals(chosen)) {
            app = null;
            reset();
        }
        chosen = now;
        if (again == null) again = new Retry(core().exec()::later, 5000, 15000, 30000, 60000);
        again.reset();
        if (app != null) showCard();
        look();
    }

    @Override
    void stop() {
        loading.cancel();
        if (again != null) again.cancel();
        endLink();
    }

    /** Also when the app is known already: it may have been removed or changed. */
    private void look() {
        PackageManager pm = core().app().getPackageManager();
        String wanted = chosen;
        loading.cancel();
        loading = core().exec().load(() -> find(pm, wanted), found -> host.guard(() -> {
            if (!visible) return;
            again.reset();
            boolean same = app != null && app.name.equals(found.name);
            app = found;
            showCard();
            if (card != null) card.fill();
            if (!same || link == null) follow();
        }).run(), e -> host.guard(() -> {
            // The app is there, only its name or picture could not be read just now.
            if (!visible || app != null && !(e instanceof PackageManager.NameNotFoundException)) return;
            gone();
        }).run());
    }

    private static Found find(PackageManager pm, String chosen) throws PackageManager.NameNotFoundException {
        ComponentName name = chosen.isEmpty() ? PhoneRules.known(pm) : ComponentName.unflattenFromString(chosen);
        if (name == null) throw new PackageManager.NameNotFoundException();
        ActivityInfo info = pm.getActivityInfo(name, 0);
        return new Found(name, info.loadLabel(pm), icon(pm, info));
    }

    /** The icon is shown larger than usual, so a finer picture than the one for this screen is wanted. */
    private static Drawable icon(PackageManager pm, ActivityInfo info) throws PackageManager.NameNotFoundException {
        int id = info.getIconResource();
        if (id != 0) {
            try {
                Drawable fine = pm.getResourcesForApplication(info.applicationInfo)
                        .getDrawableForDensity(id, DisplayMetrics.DENSITY_XXHIGH, null);
                if (fine != null) return fine;
            } catch (Resources.NotFoundException e) {
                // Then the usual one.
            }
        }
        return info.loadIcon(pm);
    }

    private void gone() {
        endLink();
        app = null;
        if (chosen.isEmpty()) {
            say(WidgetState.Status.NEEDS_SETUP, "no_app", R.string.info_phone_choose, R.string.info_phone_choose_button,
                    this::openSettings);
        } else {
            say(WidgetState.Status.NEEDS_SETUP, "app_missing", R.string.info_phone_missing,
                    R.string.info_phone_choose_button, this::openSettings);
        }
        // Just being installed or updated: it may come.
        again.soon(host.guard(() -> {
            if (visible) look();
        }));
    }

    private void showCard() {
        live(WidgetState.Status.OK, "shortcut");
    }

    @Override
    View content(Context c) {
        card = new Card(c);
        card.fill();
        return card;
    }

    @Override
    public void destroy() {
        super.destroy();
        card = null;
        app = null;
    }

    private void openApp() {
        if (!visible || app == null) return;
        if (!Launch.app(host.context(), app.name.flattenToString(), null)) gone();
    }

    private void openSettings() {
        host.openSettings(InfoModule.PHONE_SECTION);
    }

    // What the app plays

    /** Without the access nothing is said and nothing is asked: the card works as well without it. */
    private void follow() {
        endLink();
        link = new MediaLink(core().app(), host, this::musicChanged, app.name.getPackageName());
        if (!link.start()) link = null;
        musicChanged();
    }

    private void endLink() {
        if (link != null) link.stop();
        link = null;
    }

    private void musicChanged() {
        if (visible && card != null) card.music();
    }

    @Override
    public void previous() {
        if (link != null) link.previous();
    }

    @Override
    public void toggle() {
        if (link != null) link.toggle();
    }

    @Override
    public void next() {
        if (link != null) link.next();
    }

    /** Icon, what it is for, name of the app and what a tap does; the music, if any, at the lower edge. */
    private final class Card extends LinearLayout {
        private final LinearLayout middle;
        private final LinearLayout texts;
        private final ImageView icon;
        private final TextView title;
        private final TextView name;
        private final TextView hint;
        private final MediaStrip strip;
        private final int gap;
        private boolean music;

        Card(Context c) {
            super(c);
            gap = Ui.dp(c, PhoneFit.GAP);
            setOrientation(VERTICAL);
            setPadding(gap, gap, gap, gap);
            setBackground(Ui.touchArea(c, 0, palette.text));
            setFocusable(true);
            setOnClickListener(v -> openApp());

            middle = new LinearLayout(c);
            middle.setOrientation(VERTICAL);
            middle.setGravity(Gravity.CENTER);
            icon = new ImageView(c);
            icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            LayoutParams lp = new LayoutParams(0, 0);
            lp.bottomMargin = gap;
            middle.addView(icon, lp);
            texts = new LinearLayout(c);
            texts.setOrientation(VERTICAL);
            title = line(c, palette.text, 20, 2);
            title.setText(R.string.info_phone_title);
            name = line(c, palette.textDim, Ui.TEXT_MIN, 1);
            hint = line(c, palette.accentText, Ui.TEXT_MIN, 1);
            hint.setText(R.string.info_camera_tap);
            middle.addView(texts, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
            addView(middle, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1));

            strip = new MediaStrip(c, palette, PhoneWidget.this);
            addView(strip, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            music();
        }

        private TextView line(Context c, int color, int sp, int most) {
            TextView t = Ui.text(c, color, sp);
            t.setMaxLines(most);
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setGravity(Gravity.CENTER);
            t.setIncludeFontPadding(false);
            texts.addView(t, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            return t;
        }

        void fill() {
            name.setText(app == null ? "" : app.label);
            boolean own = app != null && app.icon != null;
            icon.setImageTintList(own ? null : ColorStateList.valueOf(palette.accentText));
            if (own) icon.setImageDrawable(app.icon);
            else icon.setImageResource(R.drawable.info_phone);
        }

        void music() {
            boolean now = link != null && link.active();
            if (now) {
                String song = link.title();
                strip.set(song.isEmpty() ? getContext().getString(R.string.info_media_untitled) : song, link.artist(),
                        link.playing());
            }
            if (now == music) return;
            music = now;
            requestLayout();
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            float density = getResources().getDisplayMetrics().density;
            fit(new PhoneFit((int) (MeasureSpec.getSize(widthSpec) / density),
                    (int) (MeasureSpec.getSize(heightSpec) / density), music));
            super.onMeasure(widthSpec, heightSpec);
        }

        /** Changes only what is different, because a change asks for another layout. */
        private void fit(PhoneFit f) {
            MediaStrip.see(strip, f.buttons);
            strip.fit(f.song, f.previous);
            MediaStrip.see(hint, f.hint);
            LayoutParams lp = (LayoutParams) icon.getLayoutParams();
            int size = Ui.dp(getContext(), f.icon);
            if (lp.width == size && f.tall == (middle.getOrientation() == VERTICAL)) return;
            middle.setOrientation(f.tall ? VERTICAL : HORIZONTAL);
            lp.width = size;
            lp.height = size;
            lp.setMargins(0, 0, f.tall ? 0 : gap, f.tall ? gap : 0);
            icon.setLayoutParams(lp);
            int side = f.tall ? Gravity.CENTER : Gravity.START;
            for (int i = 0; i < texts.getChildCount(); i++) ((TextView) texts.getChildAt(i)).setGravity(side);
        }
    }
}
