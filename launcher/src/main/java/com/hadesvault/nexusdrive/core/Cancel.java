package com.hadesvault.nexusdrive.core;

/** Handle for something that can be stopped: a task, a timer or a listener. Calling it twice is harmless. */
public interface Cancel {
    Cancel NONE = () -> { };

    void cancel();
}
