package com.balikuep.photo;

import java.nio.charset.StandardCharsets;

/** Recognizes JPG, PNG, and WebP from the first bytes. A file's name and declared type can be wrong. */
final class PhotoType {

    private PhotoType() {
    }

    static boolean isSupported(byte[] file) {
        return isJpg(file) || isPng(file) || isWebp(file);
    }

    private static boolean isJpg(byte[] file) {
        return hasBytes(file, 0, new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});
    }

    private static boolean isPng(byte[] file) {
        return hasBytes(file, 0, new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'});
    }

    /** "RIFF", four bytes with the size, then "WEBP". */
    private static boolean isWebp(byte[] file) {
        return hasBytes(file, 0, "RIFF".getBytes(StandardCharsets.US_ASCII))
                && hasBytes(file, 8, "WEBP".getBytes(StandardCharsets.US_ASCII));
    }

    private static boolean hasBytes(byte[] file, int start, byte[] expected) {
        if (file.length < start + expected.length) {
            return false;
        }
        for (int i = 0; i < expected.length; i++) {
            if (file[start + i] != expected[i]) {
                return false;
            }
        }
        return true;
    }
}
