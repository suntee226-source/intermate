package com.example.interview_backend.domain.admin.question.service;

import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionResponse;
import com.example.interview_backend.domain.admin.question.dto.SimilarQuestionSearchResponse;
import com.example.interview_backend.domain.question.repository.QuestionRepository;
import com.example.interview_backend.domain.question.repository.SimilarQuestionQuery.SimilarQuestionCandidate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

/**
 * 건의된 질문과 비슷한 기존 질문을 찾는다 (#79).
 * 1) 문장에서 키워드를 뽑아 LIKE 로 키워드가 많이 걸린 질문을 후보로 넉넉히 가져오고
 * 2) 후보마다 문장 유사도(bigram)와 키워드 일치율을 계산해 다시 정렬한다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SimilarQuestionService {

    public static final int DEFAULT_LIMIT = 10;
    public static final int MAX_LIMIT = 50;
    // LIKE 로 가져올 후보 수. 키워드 일치 수만으로 자른 뒤 문장 유사도로 다시 정렬하므로 결과 수보다 넉넉히 둔다
    static final int CANDIDATE_LIMIT = 300;

    private final QuestionRepository questionRepository;

    public SimilarQuestionSearchResponse search(String content, Integer limit) {
        int size = limit == null ? DEFAULT_LIMIT : Math.min(Math.max(limit, 1), MAX_LIMIT);
        List<String> keywords = QuestionKeywordExtractor.extract(content);
        List<SimilarQuestionResponse> questions = questionRepository.findSimilarCandidates(keywords, CANDIDATE_LIMIT).stream()
                .map(candidate -> score(content, keywords, candidate))
                .sorted(Comparator.comparingInt(SimilarQuestionResponse::similarity).reversed()
                        .thenComparing(Comparator.comparingInt(SimilarQuestionResponse::textSimilarity).reversed())
                        .thenComparing(Comparator.comparing(SimilarQuestionResponse::questionId).reversed()))
                .limit(size)
                .toList();
        return new SimilarQuestionSearchResponse(keywords, questions);
    }

    static SimilarQuestionResponse score(String content, List<String> keywords, SimilarQuestionCandidate candidate) {
        String normalized = QuestionKeywordExtractor.normalize(candidate.content());
        List<String> matched = keywords.stream().filter(normalized::contains).toList();
        double keywordRatio = keywords.isEmpty() ? 0.0 : (double) matched.size() / keywords.size();
        double text = TextSimilarity.dice(content, candidate.content());
        return new SimilarQuestionResponse(
                candidate.id(),
                candidate.content(),
                candidate.categoryId(),
                candidate.categoryName(),
                candidate.difficulty(),
                candidate.active(),
                candidate.parentQuestionId(),
                toPercent((text + keywordRatio) / 2),
                toPercent(text),
                matched);
    }

    private static int toPercent(double ratio) {
        return (int) Math.round(ratio * 100);
    }
}
