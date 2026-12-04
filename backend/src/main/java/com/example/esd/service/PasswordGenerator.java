package com.example.esd.service;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.security.SecureRandom;

/** Random first-login passwords like "k7Rm-Q2xv-9pTb" (no 0/O/1/l/I, so they read clearly in an email). */
public final class PasswordGenerator {
    private static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * bcrypt cost 4 instead of 10 (64x faster) for these generated passwords only: they are 12 random characters
     * (~70 bits, not guessable at any hash speed) and must be replaced on first login, where the student's own
     * password is hashed at full cost. Without this, importing 150 students takes minutes on a small free server.
     */
    private static final BCryptPasswordEncoder FAST = new BCryptPasswordEncoder(4);

    private PasswordGenerator() {}

    /** Hash in the app's {bcrypt} format, so the normal PasswordEncoder can check it. */
    public static String hashTemporary(String plain) {
        return "{bcrypt}" + FAST.encode(plain);
    }

    public static String generate() {
        StringBuilder sb = new StringBuilder(14);
        for (int i = 0; i < 12; i++) {
            if (i > 0 && i % 4 == 0) sb.append('-');
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
