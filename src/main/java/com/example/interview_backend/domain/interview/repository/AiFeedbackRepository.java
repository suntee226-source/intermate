package com.example.interview_backend.domain.interview.repository;

import com.example.interview_backend.domain.interview.entity.AiFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AiFeedbackRepository extends JpaRepository<AiFeedback, Long> {

    Optional<AiFeedback> findByAnswerId(Long answerId);

    List<AiFeedback> findByAnswerIdIn(Collection<Long> answerIds);
}
