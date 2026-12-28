/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import java.util.Collections;
import java.util.List;

/** The checked answer to one request to the car. */
final class Reply {
    enum Status {
        /** At least one control unit has answered the question. */
        OK,
        NO_DATA,
        /** A control unit has refused. */
        REFUSED,
        /** The adapter finds no connection to the car, usually because the ignition is off. */
        NO_CAR,
        /** Disturbance on the line, or the adapter could not follow. */
        FAULT,
        /** The adapter does not know the command. */
        NOT_UNDERSTOOD,
        /** The adapter has restarted and lost its settings. */
        RESTARTED,
        /** Nothing in the answer makes sense. */
        GARBAGE
    }

    /** One complete message, starting with the service byte. */
    static final class Message {
        /** Address of the control unit, or 0 when not known. */
        final int ecu;
        private final byte[] data;

        Message(int ecu, byte[] data) {
            this.ecu = ecu;
            this.data = data;
        }

        int length() {
            return data.length;
        }

        /** The byte as 0 to 255. */
        int at(int index) {
            return data[index] & 0xFF;
        }
    }

    final Status status;
    /** Only messages that answer the question, lowest address first. Empty unless the status is OK. */
    final List<Message> messages;
    /** Parts of the answer were lost or unreadable: a list in it may be incomplete. */
    final boolean damaged;
    final Protocol protocol;

    Reply(Status status, List<Message> messages, boolean damaged, Protocol protocol) {
        this.status = status;
        this.messages = Collections.unmodifiableList(messages);
        this.damaged = damaged;
        this.protocol = protocol;
    }

    boolean ok() {
        return status == Status.OK;
    }
}
