package com.example.interview_backend.domain.member.entity;

import java.util.random.RandomGenerator;

/** 같은 닉네임을 쓰는 회원을 구분하는 4자리 숫자 태그. "0000"~"9999" */
public final class NicknameTag {

    public static final int LENGTH = 4;
    public static final int CAPACITY = 10_000;

    private NicknameTag() {
    }

    public static String format(int value) {
        if (value < 0 || value >= CAPACITY) {
            throw new IllegalArgumentException("nickname tag out of range: " + value);
        }
        return String.format("%04d", value);
    }

    public static String random(RandomGenerator random) {
        return format(random.nextInt(CAPACITY));
    }
}
