-- V3: 닉네임 중복 허용 + 4자리 태그로 구분 (예: 개발자#0427)
-- 기존 닉네임은 모두 서로 달라서 아무 태그를 붙여도 (nickname, nickname_tag) 가 겹치지 않는다

alter table members
    add column nickname_tag varchar(4);

update members
set nickname_tag = lpad(floor(rand() * 10000), 4, '0')
where nickname_tag is null;

alter table members
    modify nickname_tag varchar(4) not null;

alter table members
    drop index uk_members_nickname;

alter table members
    add constraint uk_members_nickname_tag unique (nickname, nickname_tag);
