package com.example.interview_backend.domain.category.service;

import com.example.interview_backend.common.error.BusinessException;
import com.example.interview_backend.common.error.ErrorCode;
import com.example.interview_backend.domain.category.Category;
import com.example.interview_backend.domain.category.dto.CategoryResponse;
import com.example.interview_backend.domain.category.repository.CategoryRepository;
import com.example.interview_backend.domain.question.QuestionDifficulty;
import com.example.interview_backend.domain.question.QuestionType;
import com.example.interview_backend.domain.question.repository.QuestionRepository;
import com.example.interview_backend.domain.question.repository.QuestionRepository.CandidateCount;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 카테고리 수는 많지 않으므로 전체를 한 번에 읽어 메모리에서 트리를 만든다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final QuestionRepository questionRepository;

    /**
     * 카테고리 트리와 카테고리마다 난이도별 출제 가능한 질문 수. 질문 수는 면접 시작과 같은 기준
     * (자기 자신 + 하위 카테고리, 활성 메인 기술 질문)이라 이 수만큼은 409 없이 면접을 시작할 수 있다.
     */
    public List<CategoryResponse> getTree() {
        Map<Long, List<Category>> childrenByParentId = childrenByParentId(categoryRepository.findAll());
        Map<Long, Map<QuestionDifficulty, Integer>> ownCounts = new HashMap<>();
        for (CandidateCount row : questionRepository.countCandidatesByCategoryAndDifficulty(QuestionType.TECHNICAL)) {
            ownCounts.computeIfAbsent(row.getCategoryId(), k -> new EnumMap<>(QuestionDifficulty.class))
                    .put(row.getDifficulty(), Math.toIntExact(row.getCount()));
        }
        return toResponses(childrenByParentId.getOrDefault(null, List.of()), childrenByParentId, ownCounts);
    }

    /**
     * 카테고리와 그 하위 카테고리 전체의 ID. 없는 카테고리면 CATEGORY_NOT_FOUND.
     */
    public Set<Long> getSelfAndDescendantIds(Long categoryId) {
        List<Category> all = categoryRepository.findAll();
        if (all.stream().noneMatch(c -> c.getId().equals(categoryId))) {
            throw new BusinessException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        Map<Long, List<Category>> childrenByParentId = childrenByParentId(all);

        Set<Long> ids = new LinkedHashSet<>();
        Deque<Long> queue = new ArrayDeque<>(List.of(categoryId));
        while (!queue.isEmpty()) {
            Long id = queue.poll();
            if (ids.add(id)) {
                childrenByParentId.getOrDefault(id, List.of()).forEach(child -> queue.add(child.getId()));
            }
        }
        return ids;
    }

    // 최상위 카테고리는 null 키로 묶는다 (groupingBy는 null 키를 허용하지 않아 직접 만든다)
    private static Map<Long, List<Category>> childrenByParentId(List<Category> categories) {
        Map<Long, List<Category>> map = new HashMap<>();
        for (Category category : categories) {
            Long parentId = category.getParent() == null ? null : category.getParent().getId();
            map.computeIfAbsent(parentId, k -> new ArrayList<>()).add(category);
        }
        return map;
    }

    private static List<CategoryResponse> toResponses(List<Category> categories,
                                                      Map<Long, List<Category>> childrenByParentId,
                                                      Map<Long, Map<QuestionDifficulty, Integer>> ownCounts) {
        return categories.stream()
                .sorted(Comparator.comparing(Category::getId))
                .map(c -> {
                    List<CategoryResponse> children = toResponses(
                            childrenByParentId.getOrDefault(c.getId(), List.of()), childrenByParentId, ownCounts);
                    return new CategoryResponse(c.getId(), c.getName(),
                            sumCounts(ownCounts.getOrDefault(c.getId(), Map.of()), children), children);
                })
                .collect(Collectors.toList());
    }

    // 자기 자신의 질문 수에 하위 카테고리(이미 그 하위까지 합산됨)의 질문 수를 더한다. 없는 난이도는 0
    private static Map<QuestionDifficulty, Integer> sumCounts(Map<QuestionDifficulty, Integer> own,
                                                              List<CategoryResponse> children) {
        Map<QuestionDifficulty, Integer> counts = new EnumMap<>(QuestionDifficulty.class);
        for (QuestionDifficulty difficulty : QuestionDifficulty.values()) {
            int sum = own.getOrDefault(difficulty, 0);
            for (CategoryResponse child : children) {
                sum += child.questionCounts().get(difficulty);
            }
            counts.put(difficulty, sum);
        }
        return counts;
    }
}
