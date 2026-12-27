package com.hadesvault.nexusdrive.map;

import java.io.IOException;

/** The content of the file is not a map this app can use. The code is fixed text without data from the file. */
final class MapFormatException extends IOException {
    final String code;

    MapFormatException(String code) {
        super(code);
        this.code = code;
    }
}
