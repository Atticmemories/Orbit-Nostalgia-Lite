package org.daenyx.tv;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.text.SimpleDateFormat;
import java.util.*;

/** Virtualized 24-hour cable guide in NOIRÉ visual style (#0E0E0F, #F59E0B). */
public final class NoireTimelineGuide extends View {
    public interface Listener {
        void select(Feeds.Channel channel, Feeds.Programme programme);
        void open(int channel, Feeds.Programme programme);
        default void details(int channel, Feeds.Programme programme) {}
    }

    private final List<Feeds.Channel> channels;
    private final Listener listener;
    private final Set<String> pending = new HashSet<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final float density;
    private int row = 0, top = 0;
    private long focusTime = 0;
    private boolean pressing = false, held = false;
    private final Runnable hold = this::runhold;
    private void runhold() {
        if (pressing && hasFocus()) {
            held = true;
            listener.details(row, selected(clock.getAsLong()));
        }
    }
    private final java.util.function.LongSupplier clock;
    private static final long HOUR = 3600000, DAY = 24 * HOUR, SPAN = 3 * HOUR;

    public NoireTimelineGuide(Context context, List<Feeds.Channel> data, Listener listener) {
        this(context, data, listener, System::currentTimeMillis);
    }

    NoireTimelineGuide(Context context, List<Feeds.Channel> data, Listener listener, java.util.function.LongSupplier clock) {
        super(context);
        this.clock = clock;
        this.channels = data;
        this.listener = listener;
        density = getResources().getDisplayMetrics().density;
        setFocusable(true);
        setFocusableInTouchMode(true);
        setContentDescription("Rolling 24-hour programme guide in NOIRÉ style. Up and down choose channel; left and right choose programme; OK shows details.");
    }

    private float d(float n) {
        return n * density;
    }

    private void label(Canvas c, String text, float x, float y, int color, float size, float width) {
        paint.setColor(color);
        paint.setTextSize(d(size));
        paint.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        int count = paint.breakText(text, true, width, null);
        c.drawText(count < text.length() ? text.substring(0, Math.max(0, count - 1)) + "…" : text, x, y, paint);
    }

    private Feeds.Programme selected(long now) {
        if (channels.isEmpty()) return null;
        row = Math.min(row, channels.size() - 1);
        long t = Math.max(now, focusTime);
        for (Feeds.Programme p : channels.get(row).programmes) {
            if (p.start <= t && p.stop > t) return p;
        }
        return null;
    }

    public Feeds.Channel focusedChannel() {
        return channels.get(Math.min(row, channels.size() - 1));
    }

    public void refresh() {
        long now = clock.getAsLong();
        focusTime = Math.max(now, Math.min(focusTime, now + DAY - 1));
        invalidate();
        announce();
    }

    private void announce() {
        if (!channels.isEmpty()) {
            listener.select(channels.get(Math.min(row, channels.size() - 1)), selected(clock.getAsLong()));
        }
    }

    @Override
    protected void onFocusChanged(boolean gain, int direction, Rect old) {
        super.onFocusChanged(gain, direction, old);
        if (gain) announce();
        else {
            removeCallbacks(hold);
            pressing = false;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        long now = clock.getAsLong(), end = now + DAY;
        focusTime = Math.max(now, Math.min(focusTime, end - 1));
        long page = Math.min(7, Math.max(0, (focusTime - now) / SPAN));
        long start = now + page * SPAN, stop = Math.min(end, start + SPAN);

        float left = d(getWidth() / density < 1000 ? 212 : 256), header = d(55), height = d(66), width = getWidth() - left;
        // NOIRÉ background #0E0E0F
        c.drawColor(0xFF0E0E0F);
        SimpleDateFormat fmt = new SimpleDateFormat("EEE HH:mm", Locale.getDefault());
        label(c, fmt.format(new Date(now)) + " → " + fmt.format(new Date(end)) + "  •  Rolling 24 hours (NOIRÉ)", d(8), d(18), 0xFFF59E0B, 13, getWidth() - d(16));

        for (int i = 0; i < 6; i++) {
            long t = start + i * HOUR / 2;
            label(c, new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(t)), left + width * i / 6 + d(5), d(44), 0xFFF59E0B, 12, width / 6 - d(8));
        }

        int visible = Math.max(1, (int) ((getHeight() - header) / height));
        if (row < top) top = row;
        if (row >= top + visible) top = row - visible + 1;

        for (int r = top; r < Math.min(channels.size(), top + visible); r++) {
            Feeds.Channel ch = channels.get(r);
            float y = header + (r - top) * height;
            // Surface #161618 vs Selected card #1E1E22 with Amber accent
            paint.setColor(r == row ? 0xFF1E1E22 : 0xFF161618);
            c.drawRect(0, y, left - d(5), y + height - d(5), paint);

            Bitmap logo = ArtworkRepository.cached(ch.logo);
            if (logo != null) {
                paint.setAlpha(255);
                float scale = Math.min(d(76) / logo.getWidth(), d(45) / logo.getHeight());
                float w = logo.getWidth() * scale, h = logo.getHeight() * scale, x = d(8) + (d(76) - w) / 2, t = y + d(8) + (d(45) - h) / 2;
                c.drawBitmap(logo, null, new RectF(x, t, x + w, t + h), paint);
            } else if (!ch.logo.isEmpty() && pending.add(ch.logo)) {
                ArtworkRepository.load(ch.logo, image -> {
                    pending.remove(ch.logo);
                    if (image != null) invalidate();
                });
            }

            label(c, ch.number, d(96), y + d(23), 0xFFF59E0B, 15, left - d(108));
            label(c, ch.name, d(96), y + d(46), 0xFFF4F4F5, 13, left - d(108));

            boolean any = false;
            for (Feeds.Programme p : ch.programmes) {
                if (p.stop <= start || p.start >= stop) continue;
                any = true;
                float x = left + width * (Math.max(start, p.start) - start) / (stop - start), right = left + width * (Math.min(stop, p.stop) - start) / (stop - start);
                boolean active = r == row && p.start <= focusTime && p.stop > focusTime;

                paint.setColor(active ? 0xFF2A2A2E : new int[]{0xFF161618, 0xFF1E1E22, 0xFF1E1E22, 0xFF161618}[r % 4]);
                c.drawRect(x + d(2), y, right - d(2), y + height - d(5), paint);

                if (active && hasFocus()) {
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(d(2));
                    paint.setColor(0xFFF59E0B);
                    c.drawRect(x + d(2), y, right - d(2), y + height - d(5), paint);
                    paint.setStyle(Paint.Style.FILL);
                }

                c.save();
                c.clipRect(x + d(4), y, right - d(4), y + height - d(5));
                label(c, p.title, x + d(8), y + d(24), active ? 0xFFF59E0B : 0xFFF4F4F5, 13, Math.max(0, right - x - d(16)));
                label(c, (p.episode.isEmpty() ? new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(p.start)) : p.episode) + "  " + p.subtitle, x + d(8), y + d(46), active ? 0xFFF4F4F5 : 0xFF8590A6, 11, Math.max(0, right - x - d(16)));
                c.restore();
            }
            if (!any) {
                label(c, "No schedule supplied for this period", left + d(10), y + d(32), 0xFF8590A6, 13, width - d(20));
            }
        }
    }

    @Override
    public boolean onKeyUp(int key, KeyEvent event) {
        if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
            removeCallbacks(hold);
            boolean open = pressing && !held && !event.isCanceled();
            pressing = false;
            if (open) listener.open(row, selected(clock.getAsLong()));
            return true;
        }
        return super.onKeyUp(key, event);
    }

    @Override
    public boolean onKeyDown(int key, KeyEvent event) {
        if (channels.isEmpty()) return super.onKeyDown(key, event);
        long now = clock.getAsLong();
        focusTime = Math.max(now, focusTime);
        Feeds.Programme p = selected(now);
        if (key == KeyEvent.KEYCODE_DPAD_DOWN) row = Math.min(channels.size() - 1, row + 1);
        else if (key == KeyEvent.KEYCODE_DPAD_UP) {
            if (row == 0) return super.onKeyDown(key, event);
            row--;
        } else if (key == KeyEvent.KEYCODE_DPAD_RIGHT)
            focusTime = Math.min(now + DAY - 1, p == null ? focusTime + HOUR / 2 : p.stop + 1);
        else if (key == KeyEvent.KEYCODE_DPAD_LEFT)
            focusTime = Math.max(now, p == null ? focusTime - HOUR / 2 : p.start - 1);
        else if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
            if (event.getRepeatCount() == 0 && !pressing) {
                pressing = true;
                held = false;
                postDelayed(hold, 600);
            } else if (event.isLongPress() && !held) {
                removeCallbacks(hold);
                runhold();
            }
            return true;
        } else return super.onKeyDown(key, event);
        invalidate();
        announce();
        return true;
    }
}
