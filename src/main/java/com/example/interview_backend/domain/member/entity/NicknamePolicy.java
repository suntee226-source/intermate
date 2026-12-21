package com.example.interview_backend.domain.member.entity;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;

import java.time.Duration;
import java.util.List;

public final class NicknamePolicy {

	private static final List<String> RESERVED = List.of(
			"관리자", "어드민", "admin", "administrator", "운영자", "운영팀", "스태프", "staff",
			"인터메이트", "intermate", "inter", "mate", "공식", "official", "고객센터", "시스템", "system");

	public static final Duration NICKNAME_CHANGE_INTERVAL = Duration.ofDays(30);

	public static final int MAX_LENGTH = 50;

	private NicknamePolicy() {
	}

	public static void validate(String nickname) {
		String normalized = normalize(nickname);
		for (String reserved : RESERVED) {
			if (normalized.contains(reserved)) {
				throw new BusinessException(ErrorCode.RESERVED_NICKNAME);
			}
		}
	}

	public static boolean isAllowed(String nickname) {
		String normalized = normalize(nickname);
		return RESERVED.stream().noneMatch(normalized::contains);
	}

	private static String normalize(String nickname) {
		return nickname.toLowerCase().replaceAll("[\\s_.\\-]", "");
	}

}
