-- V4: 이메일 인증에 목적(회원가입 / 비밀번호 재설정) 구분 추가
-- 기존 인증은 모두 회원가입용이다

alter table email_verifications
    add column purpose enum ('PASSWORD_RESET','SIGNUP') not null default 'SIGNUP';

alter table email_verifications
    alter column purpose drop default;

drop index idx_email_verifications_email on email_verifications;

create index idx_email_verifications_email_purpose
    on email_verifications (email, purpose);
