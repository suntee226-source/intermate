package com.example.interview_backend.domain.interview.entity;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InterviewAnswerTest {

    @Test
    void 출제_시_PENDING_제출하면_GRADING_완료하면_점수와_함께_COMPLETED() {
        InterviewAnswer answer = InterviewAnswer.create(null, null, 1);
        assertThat(answer.getStatus()).isEqualTo(AnswerStatus.PENDING);
        assertThat(answer.getAnswerText()).isNull();

        answer.submit("답변");
        assertThat(answer.getStatus()).isEqualTo(AnswerStatus.GRADING);

        answer.complete(75);
        assertThat(answer.getStatus()).isEqualTo(AnswerStatus.COMPLETED);
        assertThat(answer.getScore()).isEqualTo(75);
    }

    @Test
    void 채점에_실패한_답변은_다시_제출할_수_있다() {
        InterviewAnswer answer = InterviewAnswer.create(null, null, 1);
        answer.submit("답변");
        answer.fail();

        answer.submit("다시 제출한 답변");

        assertThat(answer.getStatus()).isEqualTo(AnswerStatus.GRADING);
        assertThat(answer.getAnswerText()).isEqualTo("다시 제출한 답변");
    }

    @Test
    void 채점_완료된_답변은_다시_제출할_수_없다() {
        InterviewAnswer answer = InterviewAnswer.create(null, null, 1);
        answer.submit("답변");
        answer.complete(90);

        assertThatThrownBy(() -> answer.submit("또 제출"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.ANSWER_ALREADY_SUBMITTED);
    }

    @Test
    void 채점_중이_아니면_완료_처리할_수_없다() {
        InterviewAnswer answer = InterviewAnswer.create(null, null, 1);

        assertThatThrownBy(() -> answer.complete(80)).isInstanceOf(IllegalStateException.class);
    }
}
