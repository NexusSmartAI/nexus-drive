/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package android.os;

/** All work runs on the one thread that draws; see screens.Stage. */
public class Handler {
    public interface Callback {
        boolean handleMessage(Message m);
    }

    private final Callback callback;

    public Handler() {
        this(null, null);
    }

    public Handler(Looper l) {
        this(l, null);
    }

    public Handler(Looper l, Callback c) {
        callback = c;
    }

    public final boolean post(Runnable r) {
        return postDelayed(r, 0);
    }

    public final boolean postDelayed(Runnable r, long ms) {
        Message m = new Message();
        m.run = r;
        return sendMessageDelayed(m, ms);
    }

    public final boolean postAtTime(Runnable r, long at) {
        return postDelayed(r, at - SystemClock.uptimeMillis());
    }

    public final boolean postAtFrontOfQueue(Runnable r) {
        return post(r);
    }

    public final boolean sendMessage(Message m) {
        return sendMessageDelayed(m, 0);
    }

    public final boolean sendMessageDelayed(Message m, long ms) {
        m.to = this;
        screens.Stage.later(m.run != null ? m.run : m, () -> dispatchMessage(m), ms);
        return true;
    }

    public final boolean sendEmptyMessage(int what) {
        return sendEmptyMessageDelayed(what, 0);
    }

    public final boolean sendEmptyMessageDelayed(int what, long ms) {
        Message m = new Message();
        m.what = what;
        return sendMessageDelayed(m, ms);
    }

    public final Message obtainMessage(int what, Object o) {
        Message m = new Message();
        m.what = what;
        m.obj = o;
        return m;
    }

    public final void removeCallbacks(Runnable r) {
        screens.Stage.forget(r);
    }

    public void dispatchMessage(Message m) {
        if (m.run != null) m.run.run();
        else if (callback == null || !callback.handleMessage(m)) handleMessage(m);
    }

    public void handleMessage(Message m) {
    }

    public final Looper getLooper() {
        return Looper.getMainLooper();
    }
}
