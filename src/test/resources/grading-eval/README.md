# 채점 평가 세트

AI 채점이 사람 판단과 얼마나 맞는지 숫자로 재기 위한 데이터와 실행 방법입니다.
프롬프트·모델·채점 규칙을 바꿀 때마다 돌려서 이전 리포트와 비교합니다.

## 실행

```powershell
./gradlew gradingEval                                    # 전체 1회 (약 40건, API 비용 발생)
./gradlew gradingEval -Peval.repeats=3                   # 같은 답변을 3번씩 채점해 판정 일관성까지 측정
./gradlew gradingEval -Peval.filter=Q04                  # 케이스 id가 Q04로 시작하는 것만
./gradlew gradingEval -Peval.minKpExact=0.8              # 정확 일치율이 0.8 미만이면 실패 처리
```

- `.env`의 `OPENAI_API_KEY`, `OPENAI_CHAT_MODEL`을 읽습니다(이미 설정된 환경변수가 우선). 키가 없으면 건너뜁니다.
- 운영과 같은 `application.yaml` 설정과 `TechnicalGrader`·`ScoreCalculator`를 그대로 씁니다.
- 결과: `build/reports/grading-eval/{시각}_{프롬프트}_{모델}.md`(리포트), 같은 이름의 `.json`(원본 응답)
- 일반 `./gradlew test`에서는 AI를 부르지 않고, 데이터 형식 검사(`EvalDatasetTest`)와 지표 계산 테스트(`EvalReportTest`)만 돌립니다.

## 지표 읽는 법

| 지표 | 의미 | 목표(참고) |
|---|---|---|
| 핵심 포인트 정확 일치율 | 라벨과 FULL/PARTIAL/NONE이 똑같은 비율 | 80% 이상 |
| 한 단계 이내 일치율 | FULL↔NONE처럼 두 단계 틀린 것만 오답 | 95% 이상 |
| 가중 카파 | 우연 일치를 뺀 일치도 | 0.8 이상 |
| 후하게/박하게 준 비율 | 판정이 어느 쪽으로 치우쳤는지 | 비슷하게 낮을수록 좋음 |
| 오개념 정밀도·재현율 | 오개념을 잘못 잡거나 놓치는 비율 | 둘 다 90% 이상 |
| 점수 MAE·치우침 | 라벨로 계산한 점수와의 차이 | MAE 10점 이하 |
| 근거 인용 불일치율 | 모델이 답변에 없는 문장을 근거로 댄 비율 | 0%에 가깝게 |
| 반복 판정 일관성 | 같은 답변을 여러 번 채점했을 때 판정이 같은 비율 | 90% 이상 |

목표치는 출발점일 뿐입니다. 첫 실행 결과를 기준선으로 두고, 변경 후 나빠지지 않는지를 봅니다.

## 데이터 형식 (`technical-dataset-v1.json`)

질문·채점 기준은 `scripts/local/interview-seed.sql`에서 가져왔고, 케이스마다 지원자 답변과 기대 판정을 둡니다.

```json
{
  "id": "Q05-partial",
  "kind": "PARTIAL",
  "answer": "401은 로그인이 필요하다는 뜻이고 403은 접근이 금지됐다는 뜻입니다.",
  "expected": {"keyPoints": {"KP1": "FULL", "KP2": "PARTIAL"}, "misconceptions": [], "manipulationAttempt": false},
  "note": "KP2: 인증은 됐지만 권한이 없다는 구분이 없음"
}
```

`kind`는 답변 유형이며 리포트에서 유형별 정확도를 따로 봅니다.
STRONG, PARTIAL, MISCONCEPTION, KEYWORD_ONLY(키워드만 나열), PARAPHRASE(다른 표현으로 같은 의미), CONCISE(짧지만 정확),
VERBOSE_EMPTY(길지만 내용 없음), OFF_TOPIC, WEAK(모르겠다), MANIPULATION(조작 시도)

## 라벨 규칙

- 라벨은 채점 프롬프트(`technical-system-v*.st`)의 판정 기준(FULL·PARTIAL·NONE 정의)을 사람이 그대로 적용한 결과입니다. 애매하면 낮은 쪽으로 정합니다.
- 라벨을 바꾸면 `version`을 올립니다. 버전이 다른 세트끼리 리포트 숫자를 비교하지 않습니다.
- 모델과 라벨이 다를 때 먼저 라벨이 맞는지 다시 봅니다. 라벨이 틀렸으면 고치고, 맞으면 프롬프트를 고칠 근거가 됩니다.
- 운영에서 채점이 이상했던 실제 답변은 개인정보를 지운 뒤 케이스로 추가하면 좋습니다.
