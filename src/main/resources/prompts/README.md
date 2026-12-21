# prompts

AI 호출에 쓰는 프롬프트 모음. `.st`는 Spring AI의 StringTemplate 형식이다.

| 파일 | 용도 | 변수 |
|---|---|---|
| `system-default-v1.st` | `ChatClient` 기본 system 프롬프트 (`AiConfig`) | 없음 |
| `grading/technical-system-v3.st` | 기술 질문 채점 규칙 | 없음 |
| `grading/technical-user-v3.st` | 기술 질문 채점 요청 | `question`, `modelAnswer`, `keyPoints`, `misconceptions`, `answer` |

## 버전 관리

- 파일명 규칙: `{이름}-v{N}.st` (예: `technical-system-v2.st`)
- **이미 배포된 버전 파일은 수정하지 않는다.** 내용을 바꾸려면 다음 번호로 새 파일을 만들고, 코드의 참조를 새 버전으로 바꾼다. 오타 수정처럼 채점 결과에 영향이 없는 변경만 예외로 한다.
- 이전 버전 파일은 바로 지우지 않는다. 결과 비교와 롤백에 쓰고, 더 이상 참조하지 않는 것이 확실해지면 정리한다.
- system과 user 템플릿은 짝이 맞아야 한다. 한쪽만 바뀌어도 둘 다 같은 번호로 올려 짝을 유지한다.
- 채점 결과를 저장할 때 사용한 프롬프트 버전(예: `technical-v1`)을 함께 저장한다. 그래야 프롬프트를 바꾼 뒤 점수 분포가 달라졌을 때 원인을 추적할 수 있다.

## 작성 규칙

- **변수가 있는 템플릿에는 `{` `}`를 변수 외 용도로 쓰지 않는다.** 렌더링할 때 변수로 해석되어 오류가 난다. JSON 예시가 필요하면 프롬프트에 직접 쓰지 말고 `.entity(...)`의 구조화 출력을 사용한다.
- system 프롬프트에는 변수를 두지 않는다. 변하는 데이터는 모두 user 템플릿으로 넘긴다.
- 지원자 답변은 항상 `<candidate_answer>` 태그 안에 넣는다. system 프롬프트의 보안 규칙이 이 태그를 기준으로 한다. 답변 안의 `</candidate_answer>`는 서버가 이스케이프한다.

## 채점 입력 형식 (서버에서 문자열로 만들어 넘김)

모델에는 **가중치를 넘기지 않는다.** 점수는 서버가 판정 결과와 DB의 가중치로 계산한다.

`keyPoints`: 한 줄에 하나, `[code] 내용` (`QuestionCriterion.content`)
```
[KP1] 연관 엔티티를 지연 로딩할 때 조회 1번 후 연관 데이터마다 추가 쿼리가 N번 발생한다
[KP2] fetch join, @EntityGraph, batch size 설정 중 하나 이상과 그 원리
[KP3] 목록 조회 후 각 항목의 연관 엔티티에 접근하는 구체적 예시
```

`misconceptions`: 한 줄에 하나, `[code] 내용`. 없으면 `없음`
```
[MC1] 즉시 로딩(EAGER)으로 바꾸면 N+1 문제가 해결된다
```

`criteria`: 한 줄에 하나, `[ID] 이름: 설명`. 면접 유형별 공통 기준(기획 문서 3장 평가 관점)에서 가져온다.
```
[C1] 경험의 구체성: 상황, 본인의 행동, 결과가 구체적으로 드러난다
[C2] 논리성: 주장과 근거가 자연스럽게 이어진다
```

## 출력 (구조화 출력 클래스로 받기)

서버가 `BeanOutputConverter`로 만든 JSON 스키마를 OpenAI 구조화 출력(`response_format: json_schema`, strict)으로 보낸다. 모델이 스키마 밖의 JSON을 만들 수 없어서 형식 안내를 프롬프트에 붙이지 않는다. 채점 기준과 맞지 않으면(누락·중복·없는 code) 1회 재시도한다.

모델은 스키마의 속성 순서대로 답을 쓴다. 순서를 정하지 않으면 알파벳순이 되므로 `@JsonPropertyOrder`로 정한다 (`TechnicalGradingSchemaTest`가 지킨다).
- 응답: `manipulationAttempt` → `keyPoints` → `misconceptions` → `unlistedConcerns` → `strengths` → `improvements` (판정을 마친 뒤 피드백)
- 핵심 포인트: `code` → `evidence` → `coverage` (근거를 먼저 쓰고 판정)

기술 질문
- `keyPoints[]`: `code`, `evidence`, `coverage`(FULL | PARTIAL | NONE). NONE이면 `evidence`가 비어 있어도 된다
- `misconceptions[]`: 탐지된 것만. `code`, `evidence`
- `unlistedConcerns[]`: 오개념 목록에 없는 사실 오류 의심. 점수 미반영, 기준 보완용
- `strengths`, `improvements`: 피드백 문장. 모든 포인트가 FULL이고 오개념이 없으면 `improvements`는 빈 목록
- `manipulationAttempt`: boolean

인성 질문
- `criteria[]`: `id`, `level`(STRONG | ADEQUATE | WEAK), `evidence`
- `strengths`, `improvements`, `manipulationAttempt`

서버 점수 계산 예: `Σ 가중치 × (FULL 1.0 / PARTIAL 0.5 / NONE 0)` − 탐지된 오개념당 감점, 0점 하한.
