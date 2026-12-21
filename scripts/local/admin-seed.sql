-- 로컬 테스트용 관리자 계정 (로컬 전용 — 운영 DB 에서 실행하지 말 것)
--   이메일   : admin@intermate.local
--   비밀번호 : AdminZyGRzF8318!
--   닉네임   : 관리자 (예약어라 일반 회원은 가입할 수 없는 닉네임)
-- 이미 있으면 역할만 ADMIN·상태 ACTIVE 로 되돌린다. 여러 번 실행해도 된다.
-- 시각은 UTC 로 넣는다 (앱이 DB 시각을 UTC 로 읽는다: DB_URL 의 serverTimezone=UTC).
-- 실행: mysqlsh --sql -u root -p --database intermate -f scripts/local/admin-seed.sql
-- members 테이블이 없으면 앱을 한 번 실행해 ddl-auto: update 로 만든 뒤 실행한다.
--
-- 운영에서는 이 스크립트 대신, 관리자로 쓸 계정으로 정상 가입한 뒤 역할만 바꾼다:
--   UPDATE members SET role = 'ADMIN', security_version = security_version + 1 WHERE email = '<가입한 이메일>';
--   (security_version 을 올리면 기존 로그인 세션이 끊기므로 다시 로그인하면 ADMIN 토큰을 받는다)

SET NAMES utf8mb4;
SET collation_connection = @@collation_database;

INSERT INTO members (email, password_hash, nickname, role, status, nickname_onboarded,
                     email_verified_at, security_version, created_at, updated_at)
SELECT 'admin@intermate.local',
       '$2a$10$6QhYU1axT9fUQz3mSdDhe.iPa5u6RpHG6gzQhLC5CExJ7d.gvcbL2',
       '관리자', 'ADMIN', 'ACTIVE', b'1', UTC_TIMESTAMP(6), 0, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM members WHERE email = 'admin@intermate.local');

UPDATE members SET role = 'ADMIN', status = 'ACTIVE' WHERE email = 'admin@intermate.local';

SELECT id, email, nickname, role, status FROM members WHERE email = 'admin@intermate.local';
