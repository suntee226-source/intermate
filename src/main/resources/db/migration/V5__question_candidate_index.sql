-- V5: 면접 출제 후보 조회(QuestionRepository.findCandidateIds)용 복합 인덱스
-- WHERE 조건 전체를 담아 결과 행만 인덱스로 읽는다 (조회 컬럼이 id 뿐이라 커버링)
-- category_id 로 시작하므로 fk_questions_category_id 가 쓰던 자동 생성 인덱스를 대신한다

create index idx_questions_candidate
    on questions (category_id, difficulty, type, is_active, parent_question_id);
