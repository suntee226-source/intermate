package com.example.interview_backend.domain.question.repository;

import com.example.interview_backend.common.util.LikePatterns;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * {@link SimilarQuestionQuery} 구현. Spring Data 가 이름(프래그먼트 인터페이스 + Impl)으로 찾아 QuestionRepository 에 붙인다.
 * 관리자만 실행하므로 인덱스를 못 타는 '%키워드%' LIKE 로 전체 질문을 훑는다.
 * 최종 순위는 서비스에서 문장 유사도로 다시 매기므로 여기서는 키워드 일치 수로만 자른다.
 */
@RequiredArgsConstructor
class SimilarQuestionQueryImpl implements SimilarQuestionQuery {

    private final EntityManager em;

    @Override
    public List<SimilarQuestionCandidate> findSimilarCandidates(List<String> keywords, int limit) {
        if (keywords.isEmpty()) {
            return List.of();
        }
        List<String> conditions = IntStream.range(0, keywords.size())
                .mapToObj(i -> "q.content like :k" + i + " escape '" + LikePatterns.ESCAPE + "'")
                .toList();
        String hits = conditions.stream()
                .map(c -> "(case when " + c + " then 1 else 0 end)")
                .collect(Collectors.joining(" + "));
        String sql = """
                select q.id, q.content, q.difficulty, q.is_active, q.parent_question_id,
                       q.category_id, c.name, %s as hits
                from questions q
                join categories c on c.id = q.category_id
                where %s
                order by hits desc, q.id desc
                """.formatted(hits, String.join(" or ", conditions));

        Query query = em.createNativeQuery(sql);
        for (int i = 0; i < keywords.size(); i++) {
            query.setParameter("k" + i, LikePatterns.contains(keywords.get(i)));
        }
        query.setMaxResults(limit);

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.getResultList();
        return rows.stream().map(SimilarQuestionQueryImpl::toCandidate).toList();
    }

    private static SimilarQuestionCandidate toCandidate(Object[] row) {
        return new SimilarQuestionCandidate(
                ((Number) row[0]).longValue(),
                (String) row[1],
                QuestionDifficulty.valueOf((String) row[2]),
                toBoolean(row[3]),
                row[4] == null ? null : ((Number) row[4]).longValue(),
                ((Number) row[5]).longValue(),
                (String) row[6]);
    }

    // MySQL bit(1) 은 드라이버 설정에 따라 Boolean·byte[]·숫자로 올 수 있다
    private static boolean toBoolean(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value instanceof Number n) {
            return n.intValue() != 0;
        }
        if (value instanceof byte[] bytes) {
            return bytes.length > 0 && bytes[0] != 0;
        }
        throw new IllegalStateException("is_active 값을 해석할 수 없습니다: " + value);
    }

}
