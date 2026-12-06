package org.moboxmc.MoBoxGame.DeathSwap.game;

import org.moboxmc.MoBoxGame.Lib.Util.MatchIdUtil;

import java.security.SecureRandom;

/**
 * 生成 8 位大写 Base36 比赛 ID。
 */
public final class MatchIdGenerator {
    private static final char[] ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();
    private static final int LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private MatchIdGenerator() {
    }

    public static String next() {
        char[] value = new char[LENGTH];
        for (int i = 0; i < LENGTH; i++) {
            value[i] = ALPHABET[RANDOM.nextInt(ALPHABET.length)];
        }
        return new String(value);
    }

    public static boolean isValid(String value) {
        return MatchIdUtil.isValid(value);
    }
}