package com.example.interview_backend.domain.member.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.member.entity.NicknameTag;
import com.example.interview_backend.domain.member.repository.MemberRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class NicknameTagAllocatorTest {

    @Mock MemberRepository memberRepository;
    @InjectMocks NicknameTagAllocator allocator;

    @Test
    void 비어_있는_태그를_4자리_숫자로_준다() {
        given(memberRepository.existsByNicknameAndNicknameTag(eq("개발자"), anyString())).willReturn(false);

        String tag = allocator.allocate("개발자");

        assertThat(tag).matches("\\d{4}");
        verify(memberRepository, never()).findNicknameTagsByNickname(anyString());
    }

    @Test
    void 무작위로_못_찾으면_남은_태그_중에서_고른다() {
        given(memberRepository.existsByNicknameAndNicknameTag(eq("개발자"), anyString())).willReturn(true);
        List<String> used = IntStream.range(0, NicknameTag.CAPACITY)
                .filter(v -> v != 427)
                .mapToObj(NicknameTag::format)
                .toList();
        given(memberRepository.findNicknameTagsByNickname("개발자")).willReturn(used);

        assertThat(allocator.allocate("개발자")).isEqualTo("0427");
    }

    @Test
    void 태그가_모두_쓰였으면_막는다() {
        given(memberRepository.existsByNicknameAndNicknameTag(eq("개발자"), anyString())).willReturn(true);
        List<String> used = IntStream.range(0, NicknameTag.CAPACITY).mapToObj(NicknameTag::format).toList();
        given(memberRepository.findNicknameTagsByNickname("개발자")).willReturn(used);

        assertThatThrownBy(() -> allocator.allocate("개발자"))
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NICKNAME_TAG_EXHAUSTED);
    }
}
