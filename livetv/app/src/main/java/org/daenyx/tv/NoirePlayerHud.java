package org.daenyx.tv;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;

/**
 * NOIRÉ styled Broadcast controls (`#0E0E0F`, `#F59E0B`).
 */
final class NoirePlayerHud extends FrameLayout {
    interface Actions {
        void pause();
        void goLive();
        void guide();
        void audio();
        void subtitles();
        void more();
        void artwork(String url, ImageView view);
    }

    // NOIRÉ Palette
    private final int GOLD = 0xFFF59E0B;
    private final int WHITE = 0xFFF4F4F5;
    private final int MUTED = 0xFFB7BAC1;
    private final int BG_DARK = 0xFF0E0E0F;

    private final TextView channel, title, metadata, nextTitle, nextMeta, start, end, liveBadge, specs;
    private final ImageView currentArt, nextArt;
    private final ProgressBar progress;
    private final Button pause;
    private final Actions actions;

    NoirePlayerHud(Context context, Actions actions) {
        super(context);
        this.actions = actions;
        setClipChildren(false);

        channel = label("", 36, GOLD);
        channel.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        channel.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        LayoutParams number = new LayoutParams(-2, d(64), Gravity.TOP | Gravity.RIGHT);
        number.setMargins(d(32), d(20), d(32), 0);
        addView(channel, number);
        channel.setShadowLayer(d(4), 0, d(1), Color.BLACK);

        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(d(32), d(52), d(32), d(20));
        panel.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x000E0E0F, 0xD90E0E0F, 0xF50E0E0F}));
        addView(panel, new LayoutParams(-1, d(272), Gravity.BOTTOM));

        LinearLayout programmes = new LinearLayout(context);
        programmes.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout currentRow = new LinearLayout(context);
        currentRow.setGravity(Gravity.CENTER_VERTICAL);
        currentArt = art();
        LinearLayout.LayoutParams poster = new LinearLayout.LayoutParams(d(48), d(72));
        poster.rightMargin = d(14);
        currentRow.addView(currentArt, poster);

        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        words.setGravity(Gravity.CENTER_VERTICAL);
        TextView currentCaption = label("NOW PLAYING (NOIRÉ)", 11, GOLD);
        currentCaption.setLetterSpacing(.08f);
        LinearLayout.LayoutParams captionSpace = new LinearLayout.LayoutParams(-1, -2);
        captionSpace.bottomMargin = d(4);
        words.addView(currentCaption, captionSpace);

        title = label("Live television", 22, WHITE);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams titleSpace = new LinearLayout.LayoutParams(-1, -2);
        titleSpace.bottomMargin = d(3);
        words.addView(title, titleSpace);

        metadata = label("", 12, MUTED);
        metadata.setSingleLine(true);
        metadata.setEllipsize(android.text.TextUtils.TruncateAt.END);
        words.addView(metadata);

        currentRow.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams currentColumn = new LinearLayout.LayoutParams(0, -1, 1.6f);
        currentColumn.rightMargin = d(32);
        programmes.addView(currentRow, currentColumn);

        LinearLayout nextRow = new LinearLayout(context);
        nextRow.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        LinearLayout nextWords = new LinearLayout(context);
        nextWords.setOrientation(LinearLayout.VERTICAL);
        nextWords.setGravity(Gravity.CENTER_VERTICAL);
        TextView caption = label("COMING UP", 11, GOLD);
        caption.setLetterSpacing(.08f);
        caption.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams nextCaptionSpace = new LinearLayout.LayoutParams(-1, -2);
        nextCaptionSpace.bottomMargin = d(4);
        nextWords.addView(caption, nextCaptionSpace);

        nextTitle = label("No upcoming programme", 22, WHITE);
        nextTitle.setGravity(Gravity.RIGHT);
        nextTitle.setSingleLine(true);
        nextTitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nextTitleSpace = new LinearLayout.LayoutParams(-1, -2);
        nextTitleSpace.bottomMargin = d(3);
        nextWords.addView(nextTitle, nextTitleSpace);

        nextMeta = label("", 12, MUTED);
        nextMeta.setGravity(Gravity.RIGHT);
        nextMeta.setSingleLine(true);
        nextMeta.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nextWords.addView(nextMeta);

        nextRow.addView(nextWords, new LinearLayout.LayoutParams(0, -2, 1));
        nextArt = art();
        LinearLayout.LayoutParams nextPoster = new LinearLayout.LayoutParams(d(48), d(72));
        nextPoster.leftMargin = d(14);
        nextRow.addView(nextArt, nextPoster);
        programmes.addView(nextRow, new LinearLayout.LayoutParams(0, -1, 1));
        panel.addView(programmes, new LinearLayout.LayoutParams(-1, d(96)));

        LinearLayout times = new LinearLayout(context);
        start = label("", 12, MUTED);
        end = label("", 12, MUTED);
        end.setGravity(Gravity.RIGHT);
        times.addView(start, new LinearLayout.LayoutParams(0, d(24), 1));
        times.addView(end, new LinearLayout.LayoutParams(0, d(24), 1));
        panel.addView(times);

        progress = new ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(1000);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF2C271D));
        panel.addView(progress, new LinearLayout.LayoutParams(-1, d(5)));

        LinearLayout controls = new LinearLayout(context);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, d(58));
        cp.topMargin = d(12);
        panel.addView(controls, cp);

        pause = control("Pause", actions::pause);
        controls.addView(pause);
        controls.addView(control("Go live", actions::goLive));
        liveBadge = label("● LIVE", 12, WHITE);
        liveBadge.setPadding(d(14), 0, d(12), 0);
        controls.addView(liveBadge);
        specs = label("", 11, MUTED);
        specs.setSingleLine(true);
        controls.addView(specs, new LinearLayout.LayoutParams(0, -1, 1));
        controls.addView(control("Guide", actions::guide));
        controls.addView(control("Audio", actions::audio));
        controls.addView(control("Subtitles", actions::subtitles));
        controls.addView(control("More", actions::more));
        setVisibility(GONE);
    }

    private int d(float n) { return (int) (n * getResources().getDisplayMetrics().density + .5f); }
    private TextView label(String value, int size, int color) {
        TextView t = new TextView(getContext());
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private ImageView art() {
        ImageView image = new ImageView(getContext());
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable frame = new GradientDrawable();
        frame.setColor(0xFF171A20);
        frame.setCornerRadius(d(4));
        frame.setStroke(d(1), 0x33F59E0B);
        image.setBackground(frame);
        image.setClipToOutline(true);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private Button control(String text, Runnable click) {
        Button b = new Button(getContext());
        b.setFocusableInTouchMode(true);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        ControlIcon icon = new ControlIcon(text);
        icon.setBounds(0, 0, d(18), d(18));
        b.setCompoundDrawables(icon, null, null, null);
        b.setCompoundDrawablePadding(d(8));
        b.setTextColor(WHITE);

        android.graphics.drawable.StateListDrawable states = new android.graphics.drawable.StateListDrawable();
        GradientDrawable focused = new GradientDrawable();
        focused.setColor(0x443E3520);
        focused.setCornerRadius(d(8));
        focused.setStroke(d(1.5f), GOLD);

        GradientDrawable idle = new GradientDrawable();
        idle.setColor(Color.TRANSPARENT);
        idle.setCornerRadius(d(8));

        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{}, idle);
        b.setBackground(states);

        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, d(38));
        p.rightMargin = d(8);
        b.setLayoutParams(p);
        b.setMinWidth(d(66));
        b.setMinimumWidth(d(66));
        b.setPadding(d(13), 0, d(13), 0);
        b.setOnClickListener(v -> click.run());
        return b;
    }

    void reveal() {
        setVisibility(VISIBLE);
        pause.requestFocus();
    }

    void update(Feeds.Channel c, boolean playing, Format video, Format audio) {
        long now = System.currentTimeMillis();
        Feeds.Programme p = c.now(now), n = c.next(now);
        channel.setText(c.number);
        title.setText(p == null ? c.name : p.title);
        metadata.setText(c.name + (p == null ? "" : (p.details().isEmpty() ? "" : "   ·   " + p.details()) + (p.subtitle.isEmpty() ? "" : "   ·   " + p.subtitle)));
        nextTitle.setText(n == null ? "No upcoming programme" : n.title);
        nextMeta.setText(n == null ? "" : clock(n.start) + "   " + n.episode);
        start.setText(p == null ? "Live broadcast" : clock(p.start));
        end.setText(p == null ? "" : clock(p.stop));
        progress.setProgress(p == null ? 0 : (int) Math.min(1000, Math.max(0, (now - p.start) * 1000 / (p.stop - p.start))));
        pause.setText(playing ? "Pause" : "Resume");
        ((ControlIcon) pause.getCompoundDrawables()[0]).kind(playing ? "Pause" : "Resume");

        android.text.SpannableString state = new android.text.SpannableString(playing ? "● LIVE" : "Ⅱ PAUSED");
        if (playing) {
            state.setSpan(new android.text.style.ForegroundColorSpan(GOLD), 0, 1, android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        liveBadge.setText(state);

        specs.setText((video == null ? "" : video.height > 0 ? video.height + "p  ·  " : "") + (video == null ? "" : codec(video.sampleMimeType)) + (audio == null ? "" : "  ·  " + codec(audio.sampleMimeType)));
        setArt(currentArt, p);
        setArt(nextArt, n);
    }

    private String codec(String mime) {
        if (mime == null) return "";
        if (MimeTypes.VIDEO_H264.equals(mime)) return "H.264";
        if (MimeTypes.VIDEO_H265.equals(mime)) return "HEVC";
        if (MimeTypes.AUDIO_AAC.equals(mime)) return "AAC";
        return mime.substring(mime.lastIndexOf('/') + 1).toUpperCase(Locale.ROOT);
    }

    private void setArt(ImageView view, Feeds.Programme programme) {
        String url = programme == null ? "" : programme.artwork;
        boolean landscape = programme != null && "Series".equalsIgnoreCase(programme.category);
        LinearLayout.LayoutParams box = (LinearLayout.LayoutParams) view.getLayoutParams();
        int width = d(landscape ? 96 : 48), height = d(landscape ? 54 : 72);
        if (box.width != width || box.height != height) {
            box.width = width;
            box.height = height;
            view.setLayoutParams(box);
        }
        if (url.equals(view.getTag())) return;
        view.setVisibility(url.isEmpty() ? GONE : VISIBLE);
        if (url.isEmpty()) {
            view.setTag(url);
            view.setImageDrawable(null);
        } else {
            actions.artwork(url, view);
        }
    }

    private String clock(long value) {
        return new SimpleDateFormat("h:mm a", Locale.getDefault()).format(new Date(value));
    }
}
