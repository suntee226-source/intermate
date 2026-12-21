-- V2: 사용자 면접 질문 건의 (#79)
-- 사용자가 건의한 질문을 관리자가 검토해 승인(questions 에 반영)하거나 반려한다

create table question_submissions (
    approved_question_id bigint,
    category_id bigint not null,
    created_at datetime(6),
    id bigint not null auto_increment,
    member_id bigint not null,
    reviewed_at datetime(6),
    reviewer_id bigint,
    updated_at datetime(6),
    review_comment varchar(500),
    content TEXT not null,
    model_answer TEXT,
    difficulty enum ('ADVANCED','BEGINNER','INTERMEDIATE') not null,
    status enum ('APPROVED','CANCELED','PENDING','REJECTED') not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

-- 관리자 목록: 상태별 최신순
create index idx_question_submissions_status_created_at
    on question_submissions (status, created_at);

-- 내 건의 목록: 회원별 최신순 (member_id 외래 키 인덱스도 겸한다)
create index idx_question_submissions_member_id_created_at
    on question_submissions (member_id, created_at);

alter table question_submissions
    add constraint fk_question_submissions_member_id
    foreign key (member_id)
    references members (id);

alter table question_submissions
    add constraint fk_question_submissions_category_id
    foreign key (category_id)
    references categories (id);

alter table question_submissions
    add constraint fk_question_submissions_reviewer_id
    foreign key (reviewer_id)
    references members (id);

alter table question_submissions
    add constraint fk_question_submissions_approved_question_id
    foreign key (approved_question_id)
    references questions (id);
