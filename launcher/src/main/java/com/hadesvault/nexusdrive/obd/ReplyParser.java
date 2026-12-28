/*
 * Copyright 2026 Prasad Madusanka <prasadmupwork@gmail.com>
 * SPDX-License-Identifier: Apache-2.0
 */
package com.hadesvault.nexusdrive.obd;

import com.hadesvault.nexusdrive.obd.Reply.Message;
import com.hadesvault.nexusdrive.obd.Reply.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reads what the adapter prints for one request. The text is not trusted: every length is checked, and a line that
 * does not fit is dropped and marked as damage. Nothing here throws because of the content.
 */
final class ReplyParser {
    /** Longest message taken from one control unit. ISO-TP allows 4095 bytes; OBD answers are far shorter. */
    static final int MAX_MESSAGE = 1024;
    private static final int MAX_LINES = 1024;
    private static final int MAX_UNITS = 16;

    private final Protocol protocol;
    private final boolean headers;
    private final int service;
    /** The number that the answer must repeat, or -1. */
    private final int number;

    private final List<Message> complete = new ArrayList<>();
    private final Map<Integer, Assembly> open = new TreeMap<>();
    private Assembly numbered;
    private int announced = -1;
    private boolean damaged;

    private ReplyParser(String command, Protocol protocol, boolean headers) {
        this.protocol = protocol;
        this.headers = headers;
        service = Integer.parseInt(command.substring(0, 2), 16);
        number = command.length() >= 4 ? Integer.parseInt(command.substring(2, 4), 16) : -1;
    }

    /**
     * @param raw     everything the adapter sent before its prompt
     * @param command the request, as it was sent
     * @param headers whether the adapter prints the sender in front of each line
     */
    static Reply parse(String raw, String command, Protocol protocol, boolean headers) {
        return new ReplyParser(command, protocol, headers).read(raw, command);
    }

    private Reply read(String raw, String command) {
        Status trouble = null;
        String[] lines = raw.split("[\r\n]+", MAX_LINES + 1);
        if (lines.length > MAX_LINES) damaged = true;
        for (int i = 0; i < Math.min(lines.length, MAX_LINES); i++) {
            String line = clean(lines[i]);
            if (line.isEmpty() || line.equals(command)) continue;
            Status s = notice(line);
            if (s != null) {
                trouble = worse(trouble, s);
            } else if (line.indexOf(':') == 1 && nibble(line.charAt(0)) >= 0) {
                numberedLine(line);
            } else if (!isHex(line)) {
                damaged = true;
            } else if (!headers) {
                bareLine(line);
            } else {
                frame(line);
            }
        }
        if (!open.isEmpty() || numbered != null) damaged = true;
        return result(trouble);
    }

    /** Removes spaces and control characters, and the progress words that some adapters put before the data. */
    private static String clean(String line) {
        StringBuilder b = new StringBuilder(line.length());
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c > ' ' && c != 0x7F && c != '>') b.append(c);
        }
        String s = b.toString().toUpperCase(Locale.ROOT);
        s = s.replaceFirst("^SEARCHING\\.*", "");
        return s.replaceFirst("^BUSINIT:?\\.*(OK)?", s.contains("ERROR") ? "BUSINIT" : "");
    }

    /** Fixed messages of the adapter. Null when the line is none of them. */
    private Status notice(String s) {
        if (s.startsWith("ELM327") || s.startsWith("LVRESET")) return Status.RESTARTED;
        if (s.equals("?")) return Status.NOT_UNDERSTOOD;
        if (s.equals("NODATA")) return Status.NO_DATA;
        if (s.startsWith("UNABLETOCONNECT") || s.startsWith("BUSINIT")) return Status.NO_CAR;
        if (s.contains("ERROR") || s.startsWith("STOPPED") || s.startsWith("BUSBUSY") || s.startsWith("BUFFERFULL")
                || s.startsWith("ACTALERT") || s.startsWith("LPALERT") || s.matches("ERR[0-9]{2}")) {
            damaged = true;
            return Status.FAULT;
        }
        return null;
    }

    private static Status worse(Status a, Status b) {
        return a == null || b.compareTo(a) > 0 ? b : a;
    }

    /** One line with a header. An odd count of digits can only be the three-digit address of short CAN. */
    private void frame(String line) {
        boolean odd = line.length() % 2 != 0;
        switch (protocol) {
            case CAN_SHORT:
                if (odd) canFrame(line, 3);
                else damaged = true;
                break;
            case CAN_LONG:
                if (odd) damaged = true;
                else canFrame(line, 8);
                break;
            case UNKNOWN:
                if (odd) canFrame(line, 3);
                else if (line.startsWith("18DAF1")) canFrame(line, 8);
                else oldFrame(line);
                break;
            case OTHER:
                damaged = true;
                break;
            default:
                if (odd) damaged = true;
                else oldFrame(line);
        }
    }

    private void canFrame(String line, int idDigits) {
        if (line.length() < idDigits + 4 || line.length() > idDigits + 16) {
            damaged = true;
            return;
        }
        int ecu = (int) Long.parseLong(line.substring(0, idDigits), 16);
        boolean fromEngineSide = idDigits == 3 ? ecu >= 0x7E8 && ecu <= 0x7EF : ecu >>> 8 == 0x18DAF1;
        if (!fromEngineSide) {
            damaged = true;
            return;
        }
        byte[] d = bytes(line, idDigits);
        int low = d[0] & 0x0F;
        switch ((d[0] & 0xF0) >> 4) {
            case 0:
                if (low == 0 || low > 7 || low >= d.length) damaged = true;
                else add(ecu, Arrays.copyOfRange(d, 1, 1 + low));
                break;
            case 1:
                int length = low << 8 | d[1] & 0xFF;
                if (d.length != 8 || length < 8 || length > MAX_MESSAGE || open.size() >= MAX_UNITS) {
                    damaged = true;
                    return;
                }
                Assembly a = new Assembly(length);
                a.append(d, 2);
                if (open.put(ecu, a) != null) damaged = true;
                break;
            case 2:
                Assembly part = open.get(ecu);
                if (part == null || low != (part.next & 0x0F)) {
                    damaged = true;
                    open.remove(ecu);
                    return;
                }
                part.append(d, 1);
                if (part.full()) {
                    open.remove(ecu);
                    add(ecu, part.data);
                }
                break;
            default:
                damaged = true;
        }
    }

    /** J1850, ISO 9141 and KWP: three header bytes, up to seven data bytes (KWP: more), one check byte. */
    private void oldFrame(String line) {
        byte[] d = line.length() > 2 * 260 ? new byte[0] : bytes(line, 0);
        int from = 3;
        int end = d.length - 1;
        if (end <= from) {
            damaged = true;
            return;
        }
        boolean kwp = protocol == Protocol.KWP || protocol == Protocol.UNKNOWN && (d[0] & 0xC0) == 0x80;
        if (kwp) {
            int length = d[0] & 0x3F;
            if (length == 0) {
                length = d[3] & 0xFF;
                from = 4;
            }
            if (length == 0 || from + length != end) {
                damaged = true;
                return;
            }
        } else if (end - from > 7) {
            damaged = true;
            return;
        }
        if (!checked(d)) {
            damaged = true;
            return;
        }
        add(d[2] & 0xFF, Arrays.copyOfRange(d, from, end));
    }

    private boolean checked(byte[] d) {
        int want = d[d.length - 1] & 0xFF;
        switch (protocol) {
            case J1850_PWM:
            case J1850_VPW:
                return crc(d, d.length - 1) == want;
            case UNKNOWN:
                return sum(d, d.length - 1) == want || crc(d, d.length - 1) == want;
            default:
                return sum(d, d.length - 1) == want;
        }
    }

    private static int sum(byte[] d, int count) {
        int s = 0;
        for (int i = 0; i < count; i++) s += d[i];
        return s & 0xFF;
    }

    /** CRC-8 of SAE J1850: polynomial 1D, start FF, inverted at the end. */
    static int crc(byte[] d, int count) {
        int c = 0xFF;
        for (int i = 0; i < count; i++) {
            c ^= d[i] & 0xFF;
            for (int b = 0; b < 8; b++) c = (c & 0x80) != 0 ? (c << 1 ^ 0x1D) & 0xFF : c << 1;
        }
        return ~c & 0xFF;
    }

    /** Adapters that cannot show headers: a whole short message, or the byte count before numbered lines. */
    private void bareLine(String line) {
        if (line.length() == 3) {
            if (announced >= 0 || numbered != null) damaged = true;
            announced = Integer.parseInt(line, 16);
        } else if (line.length() % 2 != 0 || line.length() > 2 * 260) {
            damaged = true;
        } else {
            add(0, bytes(line, 0));
        }
    }

    private void numberedLine(String line) {
        String hex = line.substring(2);
        int index = nibble(line.charAt(0));
        if (headers || hex.isEmpty() || hex.length() % 2 != 0 || hex.length() > 14 || !isHex(hex)) {
            damaged = true;
            return;
        }
        if (numbered == null) {
            if (index != 0 || announced < 1 || announced > MAX_MESSAGE) {
                damaged = true;
                return;
            }
            numbered = new Assembly(announced);
            numbered.next = 0;
        }
        if (index != (numbered.next & 0x0F)) {
            // Two control units mixed; without headers they cannot be told apart.
            damaged = true;
            numbered = null;
            announced = -1;
            return;
        }
        numbered.append(bytes(hex, 0), 0);
        if (numbered.full()) {
            add(0, numbered.data);
            numbered = null;
            announced = -1;
        }
    }

    private void add(int ecu, byte[] data) {
        complete.add(new Message(ecu, data));
    }

    private Reply result(Status trouble) {
        List<Message> good = new ArrayList<>();
        boolean refused = false;
        for (Message m : complete) {
            if (m.length() >= 2 && m.at(0) == 0x7F && m.at(1) == service) {
                // Code 78 only means "please wait".
                if (m.length() < 3 || m.at(2) != 0x78) refused = true;
            } else if (m.at(0) == service + 0x40 && (number < 0 || m.length() >= 2 && m.at(1) == number)) {
                good.add(m);
            } else {
                damaged = true;
            }
        }
        // Stable: several messages of one unit stay in their order.
        good.sort((a, b) -> Integer.compare(a.ecu, b.ecu));
        Status status;
        if (trouble == Status.RESTARTED) status = trouble;
        else if (!good.isEmpty()) status = Status.OK;
        else if (trouble != null) status = trouble;
        else status = refused ? Status.REFUSED : Status.GARBAGE;
        return new Reply(status, status == Status.OK ? good : new ArrayList<>(), damaged, protocol);
    }

    private static byte[] bytes(String hex, int from) {
        byte[] out = new byte[(hex.length() - from) / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) (nibble(hex.charAt(from + 2 * i)) << 4 | nibble(hex.charAt(from + 2 * i + 1)));
        }
        return out;
    }

    private static boolean isHex(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (nibble(s.charAt(i)) < 0) return false;
        }
        return true;
    }

    private static int nibble(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        return c >= 'A' && c <= 'F' ? c - 'A' + 10 : -1;
    }

    /** A long message that is being put together. */
    private static final class Assembly {
        final byte[] data;
        int size;
        /** Number that the next part must have. */
        int next = 1;

        Assembly(int length) {
            data = new byte[length];
        }

        /** Bytes beyond the announced length are padding. */
        void append(byte[] from, int start) {
            int n = Math.min(from.length - start, data.length - size);
            System.arraycopy(from, start, data, size, n);
            size += n;
            if (start != 2) next++;
        }

        boolean full() {
            return size == data.length;
        }
    }
}
