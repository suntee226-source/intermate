-- V1: 초기 스키마 (운영 DB 를 빈 상태에서 만든다)
-- JPA 엔티티에서 Hibernate(MySQLDialect)로 생성한 DDL 을 바탕으로, 자동 생성된 제약 이름만 읽기 쉽게 바꿨다
--   fk_<테이블>_<컬럼>, uk_<테이블>_<컬럼...>
-- 이미 적용된 마이그레이션 파일은 수정하지 않는다. 스키마를 바꿀 때는 V2__설명.sql 처럼 새 파일을 추가한다

create table ai_feedbacks (
    manipulation_attempt bit not null,
    answer_id bigint not null,
    created_at datetime(6),
    id bigint not null auto_increment,
    updated_at datetime(6),
    scoring_policy_version varchar(30) not null,
    prompt_version varchar(50) not null,
    model varchar(100) not null,
    improvements TEXT,
    strengths TEXT,
    judgements json not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table board_comments (
    board_id bigint not null,
    created_at datetime(6),
    id bigint not null auto_increment,
    member_id bigint not null,
    updated_at datetime(6),
    content varchar(1000) not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table board_posts (
    view_count integer not null,
    created_at datetime(6) not null,
    id bigint not null auto_increment,
    member_id bigint not null,
    updated_at datetime(6) not null,
    title varchar(200) not null,
    content TEXT not null,
    board_type enum ('COMMUNITY','INFO','SUGGESTION'),
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table categories (
    id bigint not null auto_increment,
    parent_id bigint,
    name varchar(255) not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table email_verifications (
    attempt_count integer not null,
    consumed_at datetime(6),
    created_at datetime(6),
    expires_at datetime(6) not null,
    id bigint not null auto_increment,
    updated_at datetime(6),
    verified_at datetime(6),
    code_hash varchar(64) not null,
    email varchar(255) not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table interview_answers (
    follow_up_seq integer not null,
    question_order integer not null,
    score integer,
    created_at datetime(6),
    id bigint not null auto_increment,
    parent_answer_id bigint,
    question_id bigint not null,
    session_id bigint not null,
    updated_at datetime(6),
    answer_text TEXT,
    status enum ('COMPLETED','FAILED','GRADING','PENDING') not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table interview_sessions (
    total_score integer,
    category_id bigint not null,
    completed_at datetime(6),
    created_at datetime(6),
    id bigint not null auto_increment,
    member_id bigint not null,
    updated_at datetime(6),
    difficulty enum ('ADVANCED','BEGINNER','INTERMEDIATE') not null,
    status enum ('ABANDONED','COMPLETED','GRADING','IN_PROGRESS') not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table login_sessions (
    created_at datetime(6),
    expires_at datetime(6) not null,
    member_id bigint not null,
    revoked_at datetime(6),
    security_version bigint not null,
    updated_at datetime(6),
    id varchar(36) not null,
    ip varchar(45),
    user_agent varchar(512),
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table members (
    nickname_onboarded bit not null,
    created_at datetime(6),
    email_verified_at datetime(6),
    id bigint not null auto_increment,
    nickname_changed_at datetime(6),
    security_version bigint not null,
    updated_at datetime(6),
    withdrawn_at datetime(6),
    email varchar(255),
    nickname varchar(255) not null,
    password_hash varchar(255),
    provider_id varchar(255),
    suspension_reason varchar(255),
    provider enum ('GOOGLE','KAKAO','NAVER'),
    role enum ('ADMIN','USER') not null,
    status enum ('ACTIVE','SUSPENDED','WITHDRAWN') not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table question_criteria (
    penalty integer,
    weight integer,
    id bigint not null auto_increment,
    question_id bigint not null,
    code varchar(10) not null,
    content TEXT not null,
    kind enum ('KEY_POINT','MISCONCEPTION') not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table questions (
    follow_up_order integer,
    is_active bit not null,
    category_id bigint not null,
    id bigint not null auto_increment,
    parent_question_id bigint,
    trigger_criterion_code varchar(10),
    content TEXT not null,
    model_answer TEXT,
    difficulty enum ('ADVANCED','BEGINNER','INTERMEDIATE') not null,
    type enum ('BEHAVIORAL','TECHNICAL') not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

create table refresh_tokens (
    created_at datetime(6),
    expires_at datetime(6) not null,
    id bigint not null auto_increment,
    revoked_at datetime(6),
    updated_at datetime(6),
    session_id varchar(36) not null,
    token_hash varchar(64) not null,
    primary key (id)
) engine=InnoDB default charset=utf8mb4 collate=utf8mb4_unicode_ci;

alter table ai_feedbacks
    add constraint uk_ai_feedbacks_answer_id unique (answer_id);

create index idx_email_verifications_email
    on email_verifications (email);

alter table interview_answers
    add constraint uk_answers_session_id_question_order_follow_up_seq unique (session_id, question_order, follow_up_seq);

create index idx_sessions_member_id_created_at
    on interview_sessions (member_id, created_at);

create index idx_sessions_member_id_status
    on interview_sessions (member_id, status);

create index idx_login_sessions_member
    on login_sessions (member_id);

alter table members
    add constraint uk_members_provider_provider_id unique (provider, provider_id);

alter table members
    add constraint uk_members_email unique (email);

alter table members
    add constraint uk_members_nickname unique (nickname);

alter table question_criteria
    add constraint uk_criteria_question_id_code unique (question_id, code);

alter table questions
    add constraint uk_questions_parent_question_id_follow_up_order unique (parent_question_id, follow_up_order);

create index idx_refresh_tokens_session
    on refresh_tokens (session_id);

alter table refresh_tokens
    add constraint uk_refresh_tokens_token_hash unique (token_hash);

alter table ai_feedbacks
    add constraint fk_ai_feedbacks_answer_id
    foreign key (answer_id)
    references interview_answers (id);

alter table board_comments
    add constraint fk_board_comments_board_id
    foreign key (board_id)
    references board_posts (id);

alter table board_comments
    add constraint fk_board_comments_member_id
    foreign key (member_id)
    references members (id);

alter table board_posts
    add constraint fk_board_posts_member_id
    foreign key (member_id)
    references members (id);

alter table categories
    add constraint fk_categories_parent_id
    foreign key (parent_id)
    references categories (id);

alter table interview_answers
    add constraint fk_interview_answers_parent_answer_id
    foreign key (parent_answer_id)
    references interview_answers (id);

alter table interview_answers
    add constraint fk_interview_answers_question_id
    foreign key (question_id)
    references questions (id);

alter table interview_answers
    add constraint fk_interview_answers_session_id
    foreign key (session_id)
    references interview_sessions (id);

alter table interview_sessions
    add constraint fk_interview_sessions_category_id
    foreign key (category_id)
    references categories (id);

alter table interview_sessions
    add constraint fk_interview_sessions_member_id
    foreign key (member_id)
    references members (id);

alter table login_sessions
    add constraint fk_login_sessions_member_id
    foreign key (member_id)
    references members (id);

alter table question_criteria
    add constraint fk_question_criteria_question_id
    foreign key (question_id)
    references questions (id);

alter table questions
    add constraint fk_questions_category_id
    foreign key (category_id)
    references categories (id);

alter table questions
    add constraint fk_questions_parent_question_id
    foreign key (parent_question_id)
    references questions (id);

alter table refresh_tokens
    add constraint fk_refresh_tokens_session_id
    foreign key (session_id)
    references login_sessions (id);
