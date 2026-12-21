-- 면접 진행 테스트용 카테고리·질문·채점 기준 (로컬 전용)
-- 상위 카테고리 6개, 하위 카테고리 30개, 메인 질문 50개, 꼬리 질문 29개.
-- 여러 번 실행해도 중복으로 들어가지 않는다 (카테고리는 이름+상위, 질문은 카테고리+내용으로 확인).
-- 실행 방법은 scripts/local/README.md 참고.

SET NAMES utf8mb4;
SET collation_connection = @@collation_database;
START TRANSACTION;

-- 카테고리
INSERT INTO categories (name, parent_id) SELECT '프론트엔드', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '프론트엔드' AND parent_id IS NULL);
SET @top = (SELECT id FROM categories WHERE name = '프론트엔드' AND parent_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO categories (name, parent_id) SELECT 'JavaScript', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'JavaScript' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'TypeScript', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'TypeScript' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'React', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'React' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'Node.js', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Node.js' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'HTML/CSS', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'HTML/CSS' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '브라우저', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '브라우저' AND parent_id = @top);

INSERT INTO categories (name, parent_id) SELECT '백엔드', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '백엔드' AND parent_id IS NULL);
SET @top = (SELECT id FROM categories WHERE name = '백엔드' AND parent_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO categories (name, parent_id) SELECT 'Java', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Java' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'Spring Boot', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Spring Boot' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'REST API', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'REST API' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'JPA', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'JPA' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'SQL', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'SQL' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '기타 서버 프레임워크', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '기타 서버 프레임워크' AND parent_id = @top);

INSERT INTO categories (name, parent_id) SELECT '데이터 및 AI', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '데이터 및 AI' AND parent_id IS NULL);
SET @top = (SELECT id FROM categories WHERE name = '데이터 및 AI' AND parent_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO categories (name, parent_id) SELECT 'Python', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'Python' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'SQL', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'SQL' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '통계', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '통계' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '머신러닝', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '머신러닝' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '데이터 처리', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '데이터 처리' AND parent_id = @top);

INSERT INTO categories (name, parent_id) SELECT '정보보안', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '정보보안' AND parent_id IS NULL);
SET @top = (SELECT id FROM categories WHERE name = '정보보안' AND parent_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO categories (name, parent_id) SELECT '네트워크', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '네트워크' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '암호화', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '암호화' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '인증·인가', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '인증·인가' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '웹 보안', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '웹 보안' AND parent_id = @top);

INSERT INTO categories (name, parent_id) SELECT '클라우드·DevOps', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '클라우드·DevOps' AND parent_id IS NULL);
SET @top = (SELECT id FROM categories WHERE name = '클라우드·DevOps' AND parent_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO categories (name, parent_id) SELECT '리눅스', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '리눅스' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '도커', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '도커' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'CI/CD', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'CI/CD' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT 'AWS', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = 'AWS' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '쿠버네티스', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '쿠버네티스' AND parent_id = @top);

INSERT INTO categories (name, parent_id) SELECT '앱 개발', NULL FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '앱 개발' AND parent_id IS NULL);
SET @top = (SELECT id FROM categories WHERE name = '앱 개발' AND parent_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO categories (name, parent_id) SELECT '안드로이드', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '안드로이드' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '코틀린', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '코틀린' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '스위프트', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '스위프트' AND parent_id = @top);
INSERT INTO categories (name, parent_id) SELECT '앱 생명주기', @top FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM categories WHERE name = '앱 생명주기' AND parent_id = @top);

-- [1] 프론트엔드 > JavaScript (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'JavaScript' ORDER BY c.id LIMIT 1);
SET @content = '자바스크립트의 클로저(closure)란 무엇이고, 어떤 상황에서 활용하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '함수가 선언될 때의 렉시컬 환경(스코프)을 기억해, 외부 함수의 실행이 끝난 뒤에도 내부 함수가 외부 함수의 변수에 접근할 수 있는 것이다. 외부에서 직접 바꿀 수 없는 private 변수(정보 은닉), 호출 사이에 상태를 유지하는 함수(카운터), 콜백·이벤트 핸들러에서 값 유지 등에 활용한다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '함수가 선언된 위치의 렉시컬 환경(스코프)을 기억한다는 원리를 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '외부 함수 실행이 끝난 뒤에도 내부 함수가 외부 변수에 접근할 수 있음을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '정보 은닉, 상태 유지, 콜백 등 활용 예를 든다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '클로저는 함수가 호출된 위치의 스코프를 기준으로 변수를 찾는다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [1] 꼬리 질문 (출제 조건: KP3)
SET @content = '자바스크립트 클로저를 이용해 외부에서 직접 수정할 수 없는 private 변수를 만드는 방법을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '외부 함수 안에 변수를 선언하고, 그 변수를 읽거나 바꾸는 내부 함수만 반환한다. 예를 들어 createCounter 안에 count를 두고 increment, get 함수만 반환하면 외부에서는 count에 직접 접근할 수 없고 반환된 함수를 통해서만 조작할 수 있다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '외부 함수 안에 변수를 두고 그 변수를 다루는 내부 함수만 반환한다' AS content, 60 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '외부에서는 변수에 직접 접근할 수 없고 반환된 함수로만 조작할 수 있음을 설명한다', 40, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [2] 프론트엔드 > JavaScript (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'JavaScript' ORDER BY c.id LIMIT 1);
SET @content = '자바스크립트 이벤트 루프의 동작 방식을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '자바스크립트는 콜 스택 하나로 코드를 실행하는 싱글 스레드이고, 타이머·네트워크 같은 비동기 작업은 브라우저(Web API)나 런타임이 처리한 뒤 완료 콜백을 큐에 넣는다. 이벤트 루프는 콜 스택이 비면 큐에서 콜백을 꺼내 실행한다. Promise의 then 같은 마이크로태스크는 매 태스크가 끝날 때마다 먼저 모두 처리되므로 setTimeout 콜백보다 먼저 실행된다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '싱글 스레드 콜 스택과, 비동기 작업은 런타임(Web API)이 처리한다는 점을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '콜 스택이 비면 이벤트 루프가 큐에서 콜백을 가져와 실행한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '마이크로태스크(Promise)가 태스크(setTimeout)보다 먼저 처리됨을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'setTimeout(fn, 0)의 콜백은 즉시 실행된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [2] 꼬리 질문 (출제 조건: KP3)
SET @content = 'Promise.then 콜백과 setTimeout(fn, 0) 콜백이 함께 대기 중일 때 어느 것이 먼저 실행되고, 그 이유는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'Promise.then 콜백이 먼저 실행된다. then 콜백은 마이크로태스크 큐에, setTimeout 콜백은 태스크(매크로태스크) 큐에 들어가고, 이벤트 루프는 현재 태스크가 끝나면 마이크로태스크 큐를 모두 비운 뒤에 다음 태스크를 실행하기 때문이다.', 'INTERMEDIATE', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'Promise.then 콜백이 먼저 실행된다고 답한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '마이크로태스크 큐와 태스크 큐를 구분해 설명한다', 40, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '태스크 하나가 끝나면 마이크로태스크 큐를 모두 비운다는 규칙을 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [3] 프론트엔드 > TypeScript (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'TypeScript' ORDER BY c.id LIMIT 1);
SET @content = '타입스크립트에서 any와 unknown 타입의 차이는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '둘 다 모든 값을 담을 수 있지만, any는 타입 검사를 끄기 때문에 어떤 속성 접근이나 연산도 허용해 타입 안정성이 사라진다. unknown은 typeof, instanceof 등으로 타입을 좁힌 뒤에만 사용할 수 있어 안전하다. 외부 입력처럼 타입을 모르는 값에는 unknown을 쓰는 것이 좋다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '둘 다 모든 타입의 값을 할당받을 수 있음을 설명한다' AS content, 20 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'any는 타입 검사를 우회해 어떤 연산도 허용함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'unknown은 타입을 좁힌 뒤에만 사용할 수 있어 더 안전함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'unknown 타입의 값은 다른 타입의 변수에 자유롭게 할당할 수 있다', NULL, 10
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [3] 꼬리 질문 (출제 조건: KP3)
SET @content = '타입스크립트에서 unknown 타입의 값을 안전하게 사용하기 위한 타입 좁히기 방법을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'typeof로 원시 타입을, instanceof로 클래스 인스턴스를 확인하거나 in 연산자로 속성 존재를 확인한다. 반복되는 검사는 반환 타입이 value is T인 사용자 정의 타입 가드 함수로 만들어 재사용한다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'typeof, instanceof 같은 내장 검사로 타입을 좁힌다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'value is T 형태의 사용자 정의 타입 가드를 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [4] 프론트엔드 > React (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'React' ORDER BY c.id LIMIT 1);
SET @content = 'React에서 state와 props의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'props는 부모 컴포넌트가 자식에게 전달하는 읽기 전용 값이고, state는 컴포넌트가 내부에서 직접 관리하는 값으로 setter(setState, useState의 set 함수)로 바꾼다. state가 바뀌면 컴포넌트가 다시 렌더링되며, 데이터는 부모에서 자식으로 한 방향으로 흐른다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'props는 부모가 전달하는 읽기 전용 데이터임을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'state는 컴포넌트가 직접 관리하며 setter로 변경함을 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'state 변경 시 리렌더링과 단방향 데이터 흐름을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '자식 컴포넌트가 props를 직접 수정해 부모의 값을 바꿀 수 있다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [4] 꼬리 질문 (출제 조건: KP3)
SET @content = 'React에서 자식 컴포넌트가 부모 컴포넌트의 state를 바꿔야 할 때 어떻게 구현하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '부모가 state와 그 state를 바꾸는 함수를 함께 가지고, 변경 함수를 props로 자식에게 내려준다. 자식은 그 콜백을 호출할 뿐이고, 데이터는 여전히 부모에서 자식으로 흐른다(상태 끌어올리기).', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '부모가 상태 변경 함수를 props로 전달하고 자식이 호출한다' AS content, 60 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '데이터는 위에서 아래로 흐르는 단방향 흐름(상태 끌어올리기)을 유지함을 설명한다', 40, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [5] 프론트엔드 > React (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'React' ORDER BY c.id LIMIT 1);
SET @content = 'React의 useEffect 의존성 배열은 어떤 역할을 하고, 잘못 설정하면 어떤 문제가 생기나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '의존성 배열에 넣은 값이 바뀔 때만 effect를 다시 실행한다. 빈 배열이면 마운트 시 한 번만, 배열을 생략하면 매 렌더링마다 실행된다. 사용하는 값을 빠뜨리면 오래된 값을 참조하는 stale closure 문제가 생기고, 렌더링마다 새로 만들어지는 객체·함수를 넣으면 effect가 계속 다시 실행되거나 무한 루프가 생긴다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '의존성 값이 바뀔 때만 effect를 다시 실행함을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '빈 배열과 배열 생략 시 실행 시점의 차이를 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '누락 시 stale closure, 매번 바뀌는 값을 넣으면 무한 실행 등 문제를 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '빈 배열을 넣으면 effect가 한 번도 실행되지 않는다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [6] 프론트엔드 > Node.js (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'Node.js' ORDER BY c.id LIMIT 1);
SET @content = 'Node.js가 싱글 스레드인데도 많은 동시 요청을 처리할 수 있는 이유는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '자바스크립트 코드는 이벤트 루프 하나에서 실행되지만 I/O는 논블로킹 비동기로 처리한다. libuv가 OS의 비동기 I/O와 스레드 풀로 실제 작업을 수행하고, 완료되면 이벤트 루프가 콜백을 실행하므로 I/O를 기다리는 동안 다른 요청을 처리할 수 있다. 반면 CPU를 오래 쓰는 작업은 이벤트 루프를 막아 전체 응답이 느려지므로 worker_threads 등으로 분리한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '논블로킹 I/O로 대기하는 동안 다른 요청을 처리함을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'libuv의 이벤트 루프와 스레드 풀이 I/O를 처리하고 콜백을 실행함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'CPU 집약 작업은 이벤트 루프를 막아 성능이 떨어짐을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'Node.js는 내부적으로 추가 스레드를 전혀 사용하지 않는다', NULL, 10
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [7] 프론트엔드 > HTML/CSS (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'HTML/CSS' ORDER BY c.id LIMIT 1);
SET @content = 'CSS 박스 모델을 설명하고, box-sizing: border-box가 무엇을 바꾸는지 알려주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '요소는 안쪽부터 content, padding, border, margin 영역으로 이루어진다. 기본값인 content-box에서는 width가 콘텐츠 영역만 가리켜 padding과 border가 더해진 만큼 실제 크기가 커진다. border-box에서는 width에 padding과 border가 포함되어 지정한 크기 그대로 그려진다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'content, padding, border, margin 네 영역을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'content-box에서는 width가 콘텐츠 영역만 가리켜 padding·border가 더해짐을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'border-box에서는 width에 padding·border가 포함됨을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'border-box를 쓰면 margin도 width에 포함된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [7] 꼬리 질문 (출제 조건: KP3)
SET @content = 'width: 200px, padding: 20px, border: 5px인 요소의 실제 화면 너비를 content-box와 border-box 각각에서 계산해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'content-box에서는 200 + 20×2 + 5×2 = 250px이다. border-box에서는 200px이며, 대신 콘텐츠 영역이 200 − 40 − 10 = 150px로 줄어든다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'content-box에서 250px로 계산한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'border-box에서 200px이고 콘텐츠 영역이 줄어듦을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [8] 프론트엔드 > 브라우저 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = '브라우저' ORDER BY c.id LIMIT 1);
SET @content = '브라우저 주소창에 URL을 입력했을 때 화면이 그려지기까지의 과정을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'DNS 조회로 도메인의 IP 주소를 얻고, 서버와 TCP(HTTPS면 TLS까지) 연결을 맺은 뒤 HTTP 요청을 보내 응답을 받는다. 브라우저는 HTML을 파싱해 DOM을, CSS를 파싱해 CSSOM을 만들고 둘을 합쳐 렌더 트리를 만든 뒤 레이아웃(위치·크기 계산)과 페인트를 거쳐 화면에 그린다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'DNS 조회로 IP 주소를 얻는 단계를 설명한다' AS content, 20 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'TCP/TLS 연결 후 HTTP 요청·응답을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'DOM·CSSOM 생성, 렌더 트리, 레이아웃, 페인트 순서를 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [8] 꼬리 질문 (출제 조건: KP3)
SET @content = '브라우저 렌더링 과정에서 리플로우(reflow)와 리페인트(repaint)의 차이는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '리플로우는 요소의 크기나 위치가 바뀌어 레이아웃을 다시 계산하는 것이고, 리페인트는 색상처럼 레이아웃 변화 없이 화면을 다시 그리는 것이다. 리플로우는 리페인트를 함께 일으키므로 비용이 더 크다. transform, opacity 변경은 합성 단계만 거쳐 둘 다 피할 수 있다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '리플로우는 크기·위치 변경으로 레이아웃을 다시 계산하는 것' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '리페인트는 레이아웃 변화 없이 다시 그리는 것', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '리플로우가 리페인트를 동반해 비용이 더 큼을 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [9] 프론트엔드 > React (ADVANCED)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '프론트엔드' AND p.parent_id IS NULL AND c.name = 'React' ORDER BY c.id LIMIT 1);
SET @content = 'React의 재조정(Reconciliation) 과정과 리스트 렌더링에서 key의 역할을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'React는 새로 렌더링한 가상 DOM 트리를 이전 트리와 비교해 바뀐 부분만 실제 DOM에 반영한다. 요소 타입이 다르면 하위 트리를 새로 만들고, 같은 레벨의 리스트는 key로 항목을 식별해 재사용·이동한다. 배열 인덱스를 key로 쓰면 항목 순서가 바뀔 때 상태가 엉뚱한 항목에 붙거나 불필요한 재생성이 일어난다.', 'ADVANCED', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '이전·새 가상 DOM을 비교해 변경 부분만 실제 DOM에 반영함을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '요소 타입이 다르면 하위 트리를 새로 만든다는 비교 규칙을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'key로 리스트 항목을 식별해 재사용함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP4', '인덱스를 key로 쓰면 순서 변경 시 상태·성능 문제가 생김을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'key는 애플리케이션 전체에서 유일해야 한다', NULL, 10
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [10] 백엔드 > Java (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'Java' ORDER BY c.id LIMIT 1);
SET @content = 'Java에서 ==와 equals()의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '==는 기본형이면 값을, 참조형이면 같은 객체를 가리키는지(참조)를 비교한다. equals()는 논리적으로 같은지를 비교하는 메서드로, Object의 기본 구현은 ==와 같아서 String처럼 값 비교가 필요한 클래스는 재정의한다. equals를 재정의하면 hashCode도 함께 재정의해야 한다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '==는 참조형에서 같은 객체인지(참조)를 비교함을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'equals는 논리적 동등성을 비교하며 클래스에서 재정의함을 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'equals를 재정의하면 hashCode도 재정의해야 함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'String은 항상 ==로 비교해도 같은 결과가 나온다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [10] 꼬리 질문 (출제 조건: KP3)
SET @content = 'Java에서 equals()만 재정의하고 hashCode()를 재정의하지 않으면 어떤 문제가 생기나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'equals가 true인 두 객체는 hashCode가 같아야 한다는 규약이 깨진다. 그러면 HashMap이나 HashSet에서 두 객체가 다른 버킷에 들어가 같은 키로 조회해도 찾지 못하거나, 같은 값이 Set에 중복 저장된다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'equals가 같으면 hashCode도 같아야 한다는 규약을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'HashMap·HashSet에서 조회 실패나 중복 저장이 생김을 설명한다', 60, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [11] 백엔드 > Java (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'Java' ORDER BY c.id LIMIT 1);
SET @content = 'Java의 가비지 컬렉션(GC)이 동작하는 방식을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'GC는 GC 루트(스택의 지역 변수, static 변수 등)에서 참조를 따라가 도달할 수 없는 객체를 찾아 메모리를 회수한다. 대부분의 객체는 금방 버려진다는 가설에 따라 힙을 Young·Old 영역으로 나누어, Young 영역은 자주 Minor GC로 정리하고 오래 살아남은 객체는 Old 영역으로 옮겨 Major GC로 정리한다. GC가 실행되는 동안 애플리케이션 스레드가 멈추는 Stop-the-world가 발생한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'GC 루트에서 도달할 수 없는 객체를 회수함을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'Young·Old 세대 구분과 Minor·Major GC를 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'Stop-the-world로 애플리케이션이 멈출 수 있음을 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '참조 카운트가 0이 되는 즉시 객체가 회수된다', NULL, 10
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [12] 백엔드 > Spring Boot (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'Spring Boot' ORDER BY c.id LIMIT 1);
SET @content = '스프링의 의존성 주입(DI)과 IoC 컨테이너를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '객체의 생성과 의존 관계 연결을 개발자가 직접 하지 않고 컨테이너가 맡는 것을 IoC(제어의 역전)라 한다. 스프링 컨테이너는 빈을 만들고 필요한 의존 객체를 외부에서 주입해 클래스 간 결합도를 낮춘다. 주입 방식에는 생성자·필드·세터 주입이 있으며, 불변성과 테스트 용이성 때문에 생성자 주입이 권장된다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '객체 생성·의존 관계 관리를 컨테이너가 맡는 IoC를 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '의존 객체를 외부에서 주입받아 결합도가 낮아짐을 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '생성자·필드·세터 주입 방식과 생성자 주입이 권장되는 점을 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [12] 꼬리 질문 (출제 조건: KP3)
SET @content = '스프링에서 필드 주입보다 생성자 주입이 권장되는 이유는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '의존성을 final로 선언해 불변으로 만들 수 있고, 필수 의존성이 빠지면 객체 생성 시점에 바로 알 수 있다. 스프링 없이도 테스트에서 생성자로 객체를 직접 만들 수 있고, 순환 참조를 애플리케이션 시작 시점에 발견할 수 있다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'final 불변성과 필수 의존성 보장을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '프레임워크 없이 테스트에서 객체를 생성할 수 있음을 설명한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '순환 참조를 시작 시점에 발견할 수 있음을 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [13] 백엔드 > Spring Boot (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'Spring Boot' ORDER BY c.id LIMIT 1);
SET @content = '스프링 @Transactional이 동작하는 원리와, 같은 클래스 안에서 메서드를 호출하면 트랜잭션이 적용되지 않는 이유를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '@Transactional은 프록시 기반 AOP로 동작해, 프록시가 메서드 호출 전후에 트랜잭션을 시작하고 커밋하거나 롤백한다. 같은 클래스 안에서 this로 다른 메서드를 호출하면 프록시를 거치지 않으므로 트랜잭션이 적용되지 않는다. 기본적으로 런타임 예외(언체크 예외)에서만 롤백한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '프록시 기반 AOP로 트랜잭션을 시작·커밋·롤백함을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '자기 호출은 프록시를 거치지 않아 적용되지 않음을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '기본 롤백 대상이 언체크 예외임을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'private 메서드에 붙인 @Transactional도 정상 적용된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [14] 백엔드 > REST API (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'REST API' ORDER BY c.id LIMIT 1);
SET @content = 'REST API에서 GET, POST, PUT, PATCH, DELETE의 차이와 멱등성에 대해 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'GET은 조회, POST는 생성, PUT은 리소스 전체 교체, PATCH는 부분 수정, DELETE는 삭제에 쓴다. 멱등성은 같은 요청을 여러 번 보내도 서버 상태가 한 번 보낸 것과 같은 성질이다. GET, PUT, DELETE는 멱등하고 POST는 멱등하지 않으며, PATCH는 구현에 따라 다르다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '각 메서드의 용도를 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '멱등성의 의미를 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '메서드별 멱등 여부(POST는 멱등하지 않음)를 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'PUT과 PATCH는 똑같이 리소스의 일부만 수정한다', NULL, 10
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [14] 꼬리 질문 (출제 조건: KP3)
SET @content = 'HTTP POST가 멱등하지 않은 이유와, 결제처럼 중복 요청이 위험한 POST를 안전하게 처리하는 방법을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'POST는 요청할 때마다 새 리소스를 만드는 등 상태를 바꾸므로 반복하면 결과가 달라진다. 클라이언트가 요청마다 고유한 멱등성 키(Idempotency-Key)를 보내고, 서버는 같은 키의 요청을 한 번만 처리한 뒤 저장해 둔 결과를 돌려주거나 DB 유니크 제약으로 중복을 막는다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'POST는 요청마다 새 리소스를 만드는 등 상태가 달라짐을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '멱등성 키 등으로 중복 처리를 막는 방법을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [15] 백엔드 > REST API (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'REST API' ORDER BY c.id LIMIT 1);
SET @content = 'HTTP 상태 코드 401과 403의 차이는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '401 Unauthorized는 인증이 되지 않은 상태, 즉 서버가 요청한 사람이 누구인지 모를 때 쓰며 로그인이나 토큰이 필요하다. 403 Forbidden은 인증은 되었지만 해당 리소스에 접근할 권한이 없을 때 쓴다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '401은 인증되지 않았거나 인증에 실패한 경우임을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '403은 인증됐지만 권한이 없는 경우임을 설명한다', 50, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '401은 권한이 없을 때, 403은 로그인하지 않았을 때 쓴다', NULL, 20
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [15] 꼬리 질문 (출제 조건: KP2)
SET @content = '로그인한 사용자가 다른 사람의 주문 정보를 조회하려 할 때 어떤 HTTP 상태 코드로 응답할지, 보안 측면의 고려사항과 함께 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '원칙적으로는 권한이 없으므로 403으로 응답한다. 다만 403은 해당 주문이 존재한다는 사실을 알려 주므로, ID를 바꿔 가며 존재 여부를 추측하는 공격을 막기 위해 없는 리소스와 똑같이 404로 응답하기도 한다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '권한이 없으므로 403으로 응답함을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '존재 여부 노출을 막기 위해 404로 응답하는 대안을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [16] 백엔드 > JPA (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'JPA' ORDER BY c.id LIMIT 1);
SET @content = 'JPA 영속성 컨텍스트의 1차 캐시와 변경 감지(dirty checking)를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '영속성 컨텍스트는 엔티티를 관리하는 공간이다. 같은 트랜잭션에서 같은 ID로 다시 조회하면 DB에 가지 않고 1차 캐시에 있는 같은 인스턴스를 반환한다. 엔티티를 조회할 때 스냅샷을 저장해 두고, flush 시점에 현재 값과 비교해 바뀐 엔티티에 대한 UPDATE를 자동으로 만든다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '영속성 컨텍스트가 엔티티를 관리함을 설명한다' AS content, 20 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '1차 캐시로 같은 ID 재조회 시 DB 조회 없이 같은 인스턴스를 반환함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'flush 시 스냅샷 비교로 변경을 감지해 UPDATE함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '1차 캐시는 애플리케이션 전체에서 공유된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [16] 꼬리 질문 (출제 조건: KP3)
SET @content = 'JPA에서 엔티티 값을 바꾸고 save()를 호출하지 않았는데도 UPDATE 쿼리가 실행되는 이유는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '영속 상태의 엔티티는 조회 시점의 스냅샷을 가지고 있고, 트랜잭션이 커밋되며 flush될 때 현재 값과 스냅샷을 비교해 달라진 엔티티의 UPDATE를 자동으로 만든다. 준영속이나 비영속 상태의 엔티티는 이 대상이 아니다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '영속 상태 엔티티의 스냅샷 비교를 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '커밋·flush 시점에 UPDATE가 자동 생성됨을 설명한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '준영속·비영속 엔티티는 대상이 아님을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [17] 백엔드 > JPA (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'JPA' ORDER BY c.id LIMIT 1);
SET @content = 'JPA에서 N+1 문제가 발생하는 원인과 해결 방법을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '연관 엔티티를 지연 로딩할 때 목록 조회 쿼리 1번 이후 각 항목의 연관 데이터에 접근할 때마다 쿼리가 N번 추가로 실행되는 문제다. fetch join이나 @EntityGraph로 한 번에 조회하거나, batch size 설정으로 IN 쿼리로 묶어 해결한다. 컬렉션 fetch join은 페이징과 함께 쓸 수 없는 등 한계가 있다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '지연 로딩 시 목록 조회 후 연관 데이터마다 추가 쿼리가 N번 실행되는 원인을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'fetch join, @EntityGraph, batch size 중 해결책과 원리를 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '컬렉션 fetch join과 페이징 같은 해결책의 한계를 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '즉시 로딩(EAGER)으로 바꾸면 N+1 문제가 해결된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [18] 백엔드 > SQL (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'SQL' ORDER BY c.id LIMIT 1);
SET @content = 'SQL에서 INNER JOIN과 LEFT OUTER JOIN의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'INNER JOIN은 조인 조건이 양쪽 테이블에서 모두 맞는 행만 반환한다. LEFT OUTER JOIN은 왼쪽 테이블의 모든 행을 반환하고, 오른쪽에 맞는 행이 없으면 오른쪽 컬럼을 NULL로 채운다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'INNER JOIN은 양쪽에서 조건이 맞는 행만 반환함을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'LEFT JOIN은 왼쪽 전체를 반환하고 없는 오른쪽 값은 NULL임을 설명한다', 50, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'LEFT JOIN은 오른쪽 테이블의 모든 행을 기준으로 한다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [18] 꼬리 질문 (출제 조건: KP2)
SET @content = 'LEFT JOIN을 사용해 주문이 한 건도 없는 회원만 조회하는 SQL을 어떻게 작성하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'SELECT m.* FROM members m LEFT JOIN orders o ON o.member_id = m.id WHERE o.id IS NULL; 처럼 회원을 왼쪽에 두고 LEFT JOIN한 뒤, 오른쪽 키가 NULL인 행만 남긴다. NOT EXISTS로도 작성할 수 있다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '회원 테이블을 왼쪽에 두고 LEFT JOIN한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'WHERE 절에서 오른쪽 키가 IS NULL인 행만 남긴다', 60, NULL
    UNION ALL SELECT @follow_up_id, 'MISCONCEPTION', 'MC1', 'o.id IS NULL 조건을 ON 절에 넣어도 같은 결과가 나온다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [19] 백엔드 > SQL (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = 'SQL' ORDER BY c.id LIMIT 1);
SET @content = '데이터베이스 인덱스의 동작 원리와, 인덱스를 걸면 오히려 손해인 경우를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '인덱스는 B+Tree처럼 정렬된 자료구조에 컬럼 값과 행 위치를 저장해, 전체를 훑지 않고 O(log n)으로 원하는 행을 찾게 한다. 대신 INSERT·UPDATE·DELETE마다 인덱스도 갱신해야 해서 쓰기가 느려지고 저장 공간이 늘어난다. 성별처럼 카디널리티가 낮은 컬럼, 자주 바뀌는 컬럼, 아주 작은 테이블에는 효과가 적다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'B+Tree 등 정렬된 자료구조로 탐색 범위를 줄임을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '쓰기 작업 시 인덱스 갱신 비용이 생김을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '카디널리티가 낮은 컬럼 등 효과가 없는 경우를 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '인덱스는 많이 만들수록 항상 조회와 저장이 모두 빨라진다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [20] 백엔드 > 기타 서버 프레임워크 (ADVANCED)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '백엔드' AND p.parent_id IS NULL AND c.name = '기타 서버 프레임워크' ORDER BY c.id LIMIT 1);
SET @content = 'Node.js(Express), Django, Spring MVC 같은 서버 프레임워크의 스레드 기반 요청 처리와 이벤트 루프 기반 요청 처리의 차이와 장단점을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'Spring MVC나 Django(WSGI)는 요청마다 스레드나 워커 프로세스를 배정해, 블로킹 코드를 그대로 써도 되지만 동시 연결 수가 스레드 수에 묶이고 메모리·컨텍스트 스위칭 비용이 든다. Node.js(Express)는 이벤트 루프 하나와 논블로킹 I/O로 적은 스레드로 많은 연결을 처리하지만, CPU를 오래 쓰는 작업이 루프를 막으면 전체가 느려진다.', 'ADVANCED', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '스레드(워커) 기반은 요청마다 스레드를 쓰고 블로킹 코드가 단순함을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '이벤트 루프 기반은 논블로킹으로 적은 스레드로 많은 연결을 처리함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '각각의 단점(스레드 수·메모리 한계, CPU 작업이 루프를 막음)을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '이벤트 루프 기반은 CPU 연산이 많은 작업에서도 항상 더 빠르다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [21] 데이터 및 AI > Python (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = 'Python' ORDER BY c.id LIMIT 1);
SET @content = '파이썬의 리스트(list)와 튜플(tuple)의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '리스트는 요소를 추가·삭제·변경할 수 있는 가변 객체이고, 튜플은 만든 뒤 바꿀 수 없는 불변 객체다. 튜플은 요소가 모두 해시 가능하면 해시 가능해서 딕셔너리 키나 집합 원소로 쓸 수 있다. 바뀌는 컬렉션에는 리스트, 고정된 레코드에는 튜플을 쓴다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '리스트는 가변, 튜플은 불변임을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '튜플은 해시 가능해 딕셔너리 키로 쓸 수 있음을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '용도 차이를 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '튜플 안에 들어 있는 리스트의 내용도 바꿀 수 없다', NULL, 10
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [21] 꼬리 질문 (출제 조건: KP2)
SET @content = '파이썬에서 리스트는 딕셔너리의 키로 쓸 수 없지만 튜플은 쓸 수 있는 이유는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '딕셔너리 키는 해시 가능해야 하고, 해시 값은 객체가 살아 있는 동안 바뀌면 안 된다. 리스트는 가변이라 해시를 제공하지 않고, 튜플은 불변이라 해시 가능하다. 단, 리스트를 담은 튜플은 해시할 수 없어 키로 쓸 수 없다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '딕셔너리 키는 해시 가능해야 하고 해시가 바뀌면 안 됨을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '리스트는 가변이라 해시 불가, 튜플은 불변이라 가능함을 설명한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '리스트를 담은 튜플은 키로 쓸 수 없음을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [22] 데이터 및 AI > Python (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = 'Python' ORDER BY c.id LIMIT 1);
SET @content = '파이썬의 GIL(Global Interpreter Lock)이 무엇이고, 멀티스레딩 성능에 어떤 영향을 주나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'CPython에서 한 번에 하나의 스레드만 파이썬 바이트코드를 실행하도록 막는 락이다. 그래서 CPU 바운드 작업은 스레드를 늘려도 병렬로 실행되지 않아 multiprocessing으로 프로세스를 나눈다. I/O 바운드 작업은 I/O를 기다리는 동안 GIL을 놓으므로 멀티스레딩이 효과가 있다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '한 번에 하나의 스레드만 바이트코드를 실행함을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'CPU 바운드 작업은 멀티스레딩 이득이 없어 멀티프로세싱을 씀을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'I/O 바운드 작업은 대기 중 GIL을 놓아 스레드가 효과 있음을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'GIL 때문에 파이썬에서는 스레드를 여러 개 만들 수 없다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [23] 데이터 및 AI > SQL (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = 'SQL' ORDER BY c.id LIMIT 1);
SET @content = 'SQL의 WHERE, GROUP BY, HAVING의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'WHERE는 그룹화하기 전에 개별 행을 거르고, GROUP BY는 행을 그룹으로 묶어 COUNT, SUM 같은 집계를 계산하며, HAVING은 집계가 끝난 그룹을 거른다. 실행 순서는 FROM → WHERE → GROUP BY → HAVING → SELECT → ORDER BY이다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'WHERE는 그룹화 전에 개별 행을 거름을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'GROUP BY는 그룹별 집계를 계산함을 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'HAVING은 집계 후 그룹을 거름을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'WHERE 절에서 COUNT(*) 같은 집계 함수를 조건으로 쓸 수 있다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [23] 꼬리 질문 (출제 조건: KP3)
SET @content = '주문 테이블에서 주문을 3건 이상 한 고객의 ID와 주문 수를 구하는 SQL을 작성하고, 조건을 WHERE가 아닌 HAVING에 둬야 하는 이유를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'SELECT customer_id, COUNT(*) FROM orders GROUP BY customer_id HAVING COUNT(*) >= 3; 주문 수는 그룹화한 뒤에 계산되는데 WHERE는 그룹화 전에 실행되므로 집계 결과로 거르는 조건은 HAVING에 둬야 한다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'customer_id로 GROUP BY하고 COUNT로 주문 수를 구한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'HAVING COUNT(*) >= 3 조건을 쓴다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '집계는 그룹화 후 계산되어 WHERE에서 쓸 수 없다는 이유를 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [24] 데이터 및 AI > 통계 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = '통계' ORDER BY c.id LIMIT 1);
SET @content = '평균과 중앙값의 차이, 그리고 어떤 상황에서 중앙값이 더 적절한지 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '평균은 모든 값의 합을 개수로 나눈 값이고, 중앙값은 값을 정렬했을 때 가운데 있는 값이다. 평균은 극단적인 값(이상치)에 크게 끌려가지만 중앙값은 영향을 덜 받는다. 소득이나 집값처럼 한쪽으로 치우친 분포에서는 중앙값이 대표값으로 더 적절하다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '평균과 중앙값의 정의를 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '평균은 이상치에 민감하고 중앙값은 덜 민감함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '소득·집값 등 치우친 분포의 예를 든다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [24] 꼬리 질문 (출제 조건: KP2)
SET @content = '데이터 1, 2, 3, 4, 100의 평균과 중앙값을 구하고, 두 값의 차이가 의미하는 바를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '평균은 110 ÷ 5 = 22, 중앙값은 3이다. 이상치 100 하나가 평균을 크게 끌어올려 대부분의 값과 동떨어지게 만들었으므로, 이 데이터의 대표값으로는 중앙값이 적절하다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '평균을 22로 계산한다' AS content, 25 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '중앙값을 3으로 계산한다', 25, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '이상치가 평균을 왜곡한다고 해석한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [25] 데이터 및 AI > 통계 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = '통계' ORDER BY c.id LIMIT 1);
SET @content = 'p-value가 무엇이고, p-value가 0.05보다 작다는 것이 무엇을 의미하는지 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'p-value는 귀무가설이 참이라고 가정했을 때, 관측한 결과만큼 또는 그보다 더 극단적인 결과가 나올 확률이다. 유의수준 0.05보다 작으면 귀무가설을 기각한다. p-value는 귀무가설이 참일 확률도, 효과의 크기도 아니다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '귀무가설이 참이라는 가정하의 확률임을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '유의수준보다 작으면 귀무가설을 기각함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '귀무가설이 참일 확률이나 효과의 크기가 아님을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'p-value는 귀무가설이 참일 확률이다', NULL, 20
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [26] 데이터 및 AI > 머신러닝 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = '머신러닝' ORDER BY c.id LIMIT 1);
SET @content = '머신러닝에서 과적합(overfitting)이란 무엇이고, 어떻게 방지하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '모델이 학습 데이터에 지나치게 맞춰져 새로운 데이터에서 성능이 떨어지는 현상으로, 학습 성능은 좋은데 검증 성능이 나쁜 것으로 확인한다. 데이터를 늘리거나, L1·L2 정규화, 드롭아웃, 조기 종료, 모델 단순화, 교차 검증 등으로 방지한다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '학습 데이터에만 맞춰 일반화 성능이 떨어지는 현상임을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '학습·검증 성능의 차이로 확인함을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '방지 기법을 두 가지 이상 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '학습 데이터 정확도가 높을수록 항상 좋은 모델이다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [26] 꼬리 질문 (출제 조건: KP2)
SET @content = '머신러닝 모델이 과적합되었는지 학습 곡선(learning curve)으로 어떻게 판단하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '학습이 진행될수록 학습 손실은 계속 줄어드는데 검증 손실이 어느 시점부터 다시 늘어나며 둘의 간격이 벌어지면 과적합이다. 둘 다 높게 유지되면 과소적합이다. 검증 손실이 가장 낮은 지점에서 조기 종료한다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '학습 손실은 줄고 검증 손실은 늘어 간격이 벌어짐을 설명한다' AS content, 60 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '둘 다 높으면 과소적합으로 구분함을 설명한다', 20, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '검증 손실 최저 지점에서 조기 종료함을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [27] 데이터 및 AI > 머신러닝 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = '머신러닝' ORDER BY c.id LIMIT 1);
SET @content = '분류 모델 평가에서 정밀도(precision)와 재현율(recall)의 차이와, 각각이 중요한 상황을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '정밀도는 TP ÷ (TP + FP)로 양성이라고 예측한 것 중 실제 양성의 비율이고, 재현율은 TP ÷ (TP + FN)로 실제 양성 중 모델이 찾아낸 비율이다. 정상 메일을 스팸으로 잘못 거르면 안 되는 스팸 필터는 정밀도가, 환자를 놓치면 안 되는 암 진단은 재현율이 중요하다. 둘은 트레이드오프 관계이며 F1 점수로 함께 본다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '정밀도의 정의를 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '재현율의 정의를 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '각각이 중요한 상황의 예를 든다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '정확도(accuracy)가 높으면 클래스 불균형 데이터에서도 좋은 모델이다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [28] 데이터 및 AI > 데이터 처리 (ADVANCED)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '데이터 및 AI' AND p.parent_id IS NULL AND c.name = '데이터 처리' ORDER BY c.id LIMIT 1);
SET @content = '대용량 데이터를 처리할 때 배치 처리와 스트림 처리의 차이, 그리고 각각에 맞는 사용 사례를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '배치 처리는 일정 기간 쌓인 데이터를 모아 한 번에 처리해 처리량은 높지만 결과가 늦게 나온다(일일 리포트, ETL, Spark). 스트림 처리는 이벤트가 도착하는 즉시 처리해 지연이 짧다(이상 거래 탐지, 실시간 대시보드, Kafka Streams, Flink). 스트림 처리는 순서가 뒤바뀌거나 늦게 도착하는 데이터, 정확히 한 번 처리 보장 같은 문제를 다뤄야 해 더 복잡하다.', 'ADVANCED', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '배치 처리는 모아서 한 번에 처리해 처리량이 높고 지연이 큼을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '스트림 처리는 도착 즉시 처리해 지연이 짧음을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '각각의 사용 사례를 든다', 20, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP4', '스트림 처리의 어려움(늦게 도착한 데이터, 정확히 한 번 처리 등)을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [29] 정보보안 > 네트워크 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '네트워크' ORDER BY c.id LIMIT 1);
SET @content = 'TCP와 UDP의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'TCP는 연결을 맺고(3-way handshake) 순서 보장, 재전송, 흐름·혼잡 제어로 신뢰성을 보장하지만 상대적으로 느리다. UDP는 연결 없이 데이터를 보내고 순서나 도착을 보장하지 않지만 빠르고 가벼워 실시간 스트리밍, 게임, DNS에 쓰인다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'TCP는 연결 지향이며 순서 보장·재전송으로 신뢰성을 보장함을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'UDP는 비연결이며 신뢰성을 보장하지 않지만 빠름을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '각각의 사용 사례를 든다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'UDP도 데이터가 반드시 보낸 순서대로 도착한다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [29] 꼬리 질문 (출제 조건: KP1)
SET @content = 'TCP의 3-way handshake 과정을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '클라이언트가 SYN을 보내고, 서버가 SYN+ACK로 응답하고, 클라이언트가 ACK를 보내 연결이 맺어진다. 이 과정에서 양쪽이 초기 시퀀스 번호를 교환하고 서로 송수신할 수 있음을 확인한다.', 'BEGINNER', true,
       @question_id, 1, 'KP1' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'SYN → SYN+ACK → ACK 순서를 설명한다' AS content, 60 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '시퀀스 번호 교환과 양방향 통신 가능 확인이라는 목적을 설명한다', 40, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [30] 정보보안 > 네트워크 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '네트워크' ORDER BY c.id LIMIT 1);
SET @content = 'HTTPS가 HTTP보다 안전한 이유와 TLS 핸드셰이크 과정을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'HTTPS는 TLS로 통신을 암호화하고, 데이터 변조를 탐지하며, 인증서로 서버의 신원을 확인한다. 핸드셰이크에서 클라이언트가 지원하는 암호 방식을 보내면(ClientHello) 서버가 방식을 고르고 인증서를 보낸다. 클라이언트는 인증서를 CA로 검증하고, 키 교환(ECDHE 등)으로 세션 키를 만든 뒤 이후 데이터는 대칭키로 암호화한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '암호화·무결성·서버 인증을 제공함을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '인증서를 CA로 검증해 서버 신원을 확인함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '키 교환으로 세션 키를 만들고 데이터는 대칭키로 암호화함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'HTTPS는 모든 데이터를 서버의 공개키로 암호화해서 주고받는다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [31] 정보보안 > 암호화 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '암호화' ORDER BY c.id LIMIT 1);
SET @content = '대칭키 암호화와 공개키(비대칭키) 암호화의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '대칭키 암호화는 암호화와 복호화에 같은 키를 써서 빠르지만 그 키를 상대와 안전하게 나누기 어렵다(AES). 공개키 암호화는 공개키와 개인키 쌍을 써서 키 배포는 쉽지만 느리다(RSA, ECC). 실제로는 공개키 방식으로 대칭키를 안전하게 나누고 데이터는 대칭키로 암호화하는 방식을 조합해 쓴다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '대칭키는 같은 키를 쓰며 빠르지만 키 공유가 어려움을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '공개키는 키 쌍을 쓰며 키 배포는 쉽지만 느림을 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '실제로는 두 방식을 조합해 씀을 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [31] 꼬리 질문 (출제 조건: KP3)
SET @content = '공개키 암호화와 대칭키 암호화를 함께 쓰는 하이브리드 방식이 필요한 이유는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '공개키 암호화는 느려서 대량의 데이터를 암호화하기에 적합하지 않고, 대칭키 암호화는 빠르지만 키를 안전하게 공유하기 어렵다. 그래서 공개키 방식(또는 키 교환)으로 대칭 세션 키를 안전하게 공유하고, 실제 데이터는 그 대칭키로 암호화한다. TLS가 대표적인 예다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '공개키는 느리고 대칭키는 키 공유가 어렵다는 각각의 한계를 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '공개키로 세션 키를 공유하고 데이터는 대칭키로 암호화함을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [32] 정보보안 > 암호화 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '암호화' ORDER BY c.id LIMIT 1);
SET @content = '비밀번호를 데이터베이스에 저장할 때 단순 해시 대신 솔트와 느린 해시 함수를 쓰는 이유는 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '단순 해시는 같은 비밀번호가 같은 해시가 되어 레인보우 테이블이나 대량 비교로 쉽게 찾을 수 있다. 사용자마다 다른 무작위 솔트를 붙이면 같은 비밀번호도 해시가 달라져 레인보우 테이블이 무력화된다. bcrypt, scrypt, Argon2처럼 의도적으로 느린 함수는 무차별 대입 비용을 크게 높인다. 비밀번호는 복호화할 수 있는 암호화가 아니라 단방향 해시로 저장해야 한다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '솔트로 같은 비밀번호도 다른 해시가 되어 레인보우 테이블을 막음을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '느린 해시 함수로 무차별 대입 비용을 높임을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '복호화 가능한 암호화가 아닌 단방향 해시로 저장함을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'SHA-256으로 한 번 해시하면 비밀번호 저장에 충분히 안전하다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [32] 꼬리 질문 (출제 조건: KP2)
SET @content = 'bcrypt 같은 비밀번호 해시 함수에서 비용 인자(cost factor)는 어떤 역할을 하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '비용 인자는 해시 계산을 반복하는 횟수(2의 cost 제곱)를 정해 계산 시간을 조절한다. 하드웨어가 빨라지면 값을 올려 무차별 대입 비용을 유지한다. 너무 높이면 로그인이 느려지고 서버 부하가 커진다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '반복 횟수로 계산 비용을 조절함을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '하드웨어 발전에 맞춰 값을 올려 공격 비용을 유지함을 설명한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '너무 높으면 로그인 지연·서버 부하가 생김을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [33] 정보보안 > 인증·인가 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '인증·인가' ORDER BY c.id LIMIT 1);
SET @content = '인증(Authentication)과 인가(Authorization)의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '인증은 사용자가 누구인지 확인하는 과정(로그인)이고, 인가는 인증된 사용자가 특정 리소스나 기능에 접근할 권한이 있는지 확인하는 과정이다. 인증이 먼저 이루어지고 그 다음 인가를 판단한다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '인증은 사용자가 누구인지 확인하는 것임을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '인가는 접근 권한을 확인하는 것임을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '인증 후 인가 순서와 예시를 든다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [33] 꼬리 질문 (출제 조건: KP2)
SET @content = '역할 기반 접근 제어(RBAC)가 무엇이고 어떤 장점이 있는지 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '사용자에게 권한을 하나하나 주지 않고, 권한을 ADMIN, USER 같은 역할에 묶은 뒤 사용자에게 역할을 부여하는 방식이다. 사람이 늘거나 바뀌어도 역할만 바꾸면 되어 관리가 단순하고, 같은 역할에 같은 권한이 일관되게 적용된다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '권한을 역할에 묶고 사용자에게 역할을 부여함을 설명한다' AS content, 60 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '관리 단순화, 일관성 등 장점을 설명한다', 40, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [34] 정보보안 > 인증·인가 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '인증·인가' ORDER BY c.id LIMIT 1);
SET @content = '세션 기반 인증과 JWT 기반 토큰 인증의 차이와 각각의 장단점을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '세션 방식은 서버가 로그인 상태를 저장하고 클라이언트는 세션 ID 쿠키만 가져, 서버에서 강제 로그아웃이 쉽지만 서버가 여러 대면 세션 저장소를 공유해야 한다. JWT는 서명된 토큰에 사용자 정보를 담아 서버가 상태를 저장하지 않아 확장이 쉽지만, 발급한 토큰을 만료 전에 무효화하기 어려워 짧은 만료와 리프레시 토큰을 함께 쓴다. JWT 페이로드는 서명만 될 뿐 암호화되지 않는다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '세션은 서버가 상태를 저장함을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'JWT는 서명된 자체 포함 토큰으로 서버가 상태를 저장하지 않음을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'JWT 무효화의 어려움과 짧은 만료·리프레시 토큰 등 장단점을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'JWT 페이로드는 암호화되어 있어 민감 정보를 넣어도 안전하다', NULL, 20
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [35] 정보보안 > 웹 보안 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '웹 보안' ORDER BY c.id LIMIT 1);
SET @content = 'XSS(Cross-Site Scripting) 공격이 무엇이고 어떻게 방어하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '공격자가 게시글 등에 악성 스크립트를 넣어 다른 사용자의 브라우저에서 실행되게 하는 공격으로, 쿠키 탈취나 사용자 대신 요청 보내기 등에 쓰인다. 출력할 때 HTML 이스케이프를 하고 innerHTML 대신 textContent 같은 안전한 API를 쓴다. 추가로 CSP로 실행 가능한 스크립트 출처를 제한하고 HttpOnly 쿠키로 피해를 줄인다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '악성 스크립트가 다른 사용자의 브라우저에서 실행되는 공격임을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '출력 이스케이프와 안전한 DOM API로 방어함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'CSP, HttpOnly 쿠키 등 추가 방어를 설명한다', 25, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [35] 꼬리 질문 (출제 조건: KP3)
SET @content = '쿠키의 HttpOnly 속성은 무엇이고, XSS 피해를 어떻게 줄여 주나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'HttpOnly 쿠키는 document.cookie 같은 자바스크립트로 읽을 수 없고 요청할 때만 브라우저가 자동으로 보낸다. 그래서 XSS가 발생해도 세션 쿠키를 훔쳐 갈 수 없다. 다만 스크립트 실행 자체나 사용자 대신 요청을 보내는 것은 막지 못한다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '자바스크립트에서 쿠키에 접근할 수 없음을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'XSS 시 세션 쿠키 탈취를 막음을 설명한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', 'XSS 자체를 막지는 못함을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [36] 정보보안 > 웹 보안 (ADVANCED)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '정보보안' AND p.parent_id IS NULL AND c.name = '웹 보안' ORDER BY c.id LIMIT 1);
SET @content = 'CSRF 공격 원리와 방어 방법을 설명하고, SameSite 쿠키 속성이 어떤 역할을 하는지 알려주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '사용자가 로그인된 상태로 악성 사이트에 접속하면, 그 사이트가 만든 요청에도 브라우저가 쿠키를 자동으로 붙여 사용자가 의도하지 않은 요청이 실행된다. 서버가 발급한 CSRF 토큰을 요청에 담게 해 검증하고, SameSite=Lax/Strict로 다른 사이트에서 시작된 요청에는 쿠키를 보내지 않게 한다. Origin 헤더를 검사하거나, 쿠키 대신 Authorization 헤더로 토큰을 보내는 방식도 CSRF에 강하다.', 'ADVANCED', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '쿠키 자동 전송을 악용해 의도치 않은 요청을 보내는 원리를 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'CSRF 토큰으로 방어함을 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'SameSite Strict·Lax의 동작을 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP4', 'Origin 검사나 Authorization 헤더 방식을 설명한다', 15, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'HTTPS를 사용하면 CSRF 공격이 막힌다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [37] 클라우드·DevOps > 리눅스 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = '리눅스' ORDER BY c.id LIMIT 1);
SET @content = '리눅스 파일 권한 chmod 755가 무엇을 의미하는지 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '권한은 소유자, 그룹, 기타 사용자 세 주체에 대해 읽기(r=4), 쓰기(w=2), 실행(x=1)을 더한 숫자로 나타낸다. 755는 소유자가 7(rwx), 그룹과 기타 사용자가 5(r-x)로, 소유자는 읽기·쓰기·실행, 나머지는 읽기와 실행만 할 수 있다는 뜻이다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '소유자·그룹·기타 사용자 세 주체를 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'r=4, w=2, x=1을 더하는 방식을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '755를 정확히 해석한다', 40, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [37] 꼬리 질문 (출제 조건: KP2)
SET @content = '리눅스에서 파일 소유자만 읽고 쓸 수 있고 다른 사용자는 아무 권한도 없게 하려면 chmod를 어떻게 지정하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'chmod 600이다. 소유자는 읽기(4)+쓰기(2)=6, 그룹과 기타 사용자는 0이다. SSH 개인키 파일에 흔히 쓴다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '600으로 지정한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '읽기 4와 쓰기 2를 더해 6이 됨을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [38] 클라우드·DevOps > 리눅스 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = '리눅스' ORDER BY c.id LIMIT 1);
SET @content = '리눅스에서 프로세스와 스레드의 차이, 그리고 좀비 프로세스가 무엇인지 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '프로세스는 독립된 메모리 공간을 가지고, 스레드는 한 프로세스 안에서 메모리를 공유하며 실행된다. 좀비 프로세스는 실행이 끝났지만 부모 프로세스가 wait()로 종료 상태를 회수하지 않아 프로세스 테이블에 남아 있는 프로세스다. 부모가 회수하거나, 부모가 종료되면 init(systemd)이 입양해 회수한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '프로세스는 독립 메모리, 스레드는 메모리를 공유함을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '좀비 프로세스는 종료 후 부모가 회수하지 않은 프로세스임을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '부모의 wait() 또는 init 입양으로 해결됨을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '좀비 프로세스는 kill -9로 바로 없앨 수 있다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [39] 클라우드·DevOps > 도커 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = '도커' ORDER BY c.id LIMIT 1);
SET @content = '도커 컨테이너와 가상 머신(VM)의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'VM은 하이퍼바이저 위에서 게스트 OS 전체를 실행해 무겁고 부팅이 느리지만 격리가 강하다. 컨테이너는 호스트 OS의 커널을 공유하고 프로세스 단위로 격리해 가볍고 빠르게 뜨지만, 커널을 공유하므로 VM보다 격리 수준이 낮다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'VM은 하이퍼바이저 위에서 게스트 OS를 포함함을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '컨테이너는 호스트 커널을 공유함을 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '가볍고 빠름과 격리 수준의 트레이드오프를 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '컨테이너마다 독립된 리눅스 커널이 실행된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [39] 꼬리 질문 (출제 조건: KP2)
SET @content = '도커 컨테이너가 호스트 커널을 공유하면서도 서로 격리될 수 있게 해 주는 리눅스 기능은 무엇인가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'namespace는 프로세스 ID, 네트워크, 마운트 등 컨테이너가 볼 수 있는 자원을 분리하고, cgroup은 CPU, 메모리 같은 자원 사용량을 제한한다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'namespace로 보이는 자원을 분리함을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'cgroup으로 자원 사용량을 제한함을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [40] 클라우드·DevOps > 도커 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = '도커' ORDER BY c.id LIMIT 1);
SET @content = 'Dockerfile에서 레이어 캐시가 동작하는 방식과, 빌드 속도를 높이기 위한 명령어 순서 전략을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'Dockerfile의 명령은 각각 레이어가 되고, 앞선 레이어와 명령·복사한 파일이 같으면 캐시를 재사용한다. 한 레이어가 바뀌면 그 뒤 레이어는 모두 다시 빌드된다. 그래서 잘 바뀌지 않는 의존성 파일(package.json, build.gradle)을 먼저 복사해 설치하고, 자주 바뀌는 소스 코드는 나중에 복사한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '명령마다 레이어가 되고 변경이 없으면 캐시를 재사용함을 설명한다' AS content, 35 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '한 레이어가 바뀌면 이후 레이어가 모두 무효화됨을 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '의존성 파일을 먼저 복사·설치하고 소스는 나중에 복사하는 전략을 설명한다', 40, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [41] 클라우드·DevOps > CI/CD (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = 'CI/CD' ORDER BY c.id LIMIT 1);
SET @content = 'CI(지속적 통합)와 CD(지속적 전달·배포)의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'CI는 개발자들이 코드를 자주 병합하고, 그때마다 자동으로 빌드·테스트해 문제를 빨리 찾는 것이다. CD는 통합된 코드를 언제든 배포할 수 있는 상태로 만들고 배포를 자동화하는 것으로, 운영 배포 전에 사람이 승인하는 지속적 전달과 테스트를 통과하면 자동으로 운영까지 배포하는 지속적 배포로 나뉜다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'CI는 자주 병합하며 자동 빌드·테스트함을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'CD는 배포를 자동화함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '지속적 전달(수동 승인)과 지속적 배포(자동)를 구분한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [41] 꼬리 질문 (출제 조건: KP3)
SET @content = '지속적 전달(Continuous Delivery)과 지속적 배포(Continuous Deployment)는 어떻게 다른가요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '둘 다 배포 가능한 산출물을 자동으로 만들지만, 지속적 전달은 운영 배포 직전에 사람이 승인하고, 지속적 배포는 테스트를 통과하면 자동으로 운영까지 배포한다. 자동 배포를 하려면 테스트 자동화에 대한 높은 신뢰가 필요하다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '지속적 전달은 운영 배포 전에 수동 승인함을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '지속적 배포는 자동으로 운영까지 배포함을 설명한다', 40, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '자동 배포에는 높은 테스트 신뢰가 필요함을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [42] 클라우드·DevOps > AWS (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = 'AWS' ORDER BY c.id LIMIT 1);
SET @content = 'AWS VPC에서 퍼블릭 서브넷과 프라이빗 서브넷의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '퍼블릭 서브넷은 라우팅 테이블에 인터넷 게이트웨이로 가는 경로가 있어 외부와 직접 통신할 수 있고, 로드 밸런서나 웹 서버를 둔다. 프라이빗 서브넷은 그 경로가 없어 외부에서 직접 접근할 수 없으므로 DB 같은 내부 자원을 둔다. 프라이빗 서브넷에서 외부로 나갈 때는 NAT 게이트웨이를 거친다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '퍼블릭 서브넷은 인터넷 게이트웨이로 라우팅됨을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '프라이빗 서브넷은 외부에서 직접 접근할 수 없어 DB 등을 둠을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '프라이빗 서브넷에서 외부로는 NAT 게이트웨이를 거침을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '퍼블릭 IP를 가진 인스턴스가 있으면 그 서브넷은 퍼블릭 서브넷이다', NULL, 10
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [42] 꼬리 질문 (출제 조건: KP3)
SET @content = 'AWS 프라이빗 서브넷의 EC2 인스턴스가 외부 인터넷에서 패키지를 내려받으려면 어떻게 구성해야 하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '퍼블릭 서브넷에 NAT 게이트웨이를 두고, 프라이빗 서브넷 라우팅 테이블의 기본 경로(0.0.0.0/0)를 NAT 게이트웨이로 향하게 한다. 이렇게 하면 안에서 밖으로 나가는 연결만 가능하고, 외부에서 먼저 들어오는 연결은 막힌다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '퍼블릭 서브넷에 NAT 게이트웨이를 둔다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '프라이빗 라우팅 테이블의 기본 경로를 NAT 게이트웨이로 지정한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '아웃바운드만 가능하고 인바운드는 막힘을 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [43] 클라우드·DevOps > 쿠버네티스 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = '쿠버네티스' ORDER BY c.id LIMIT 1);
SET @content = '쿠버네티스의 Pod, Deployment, Service는 각각 어떤 역할을 하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'Pod는 하나 이상의 컨테이너를 묶은 최소 배포 단위로, 네트워크와 스토리지를 공유하며 언제든 교체될 수 있다. Deployment는 원하는 Pod 수를 유지하고(ReplicaSet) 롤링 업데이트와 롤백을 담당한다. Service는 계속 바뀌는 Pod IP 앞에 고정된 접근 주소와 로드 밸런싱을 제공한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'Pod가 최소 배포 단위이며 교체될 수 있음을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'Deployment가 Pod 수 유지와 롤링 업데이트를 담당함을 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'Service가 고정 접근 주소와 로드 밸런싱을 제공함을 설명한다', 35, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'Pod IP는 재시작해도 바뀌지 않으므로 직접 호출해도 된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [44] 클라우드·DevOps > 쿠버네티스 (ADVANCED)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '클라우드·DevOps' AND p.parent_id IS NULL AND c.name = '쿠버네티스' ORDER BY c.id LIMIT 1);
SET @content = '쿠버네티스에서 liveness probe와 readiness probe의 차이와, 잘못 설정했을 때 생기는 문제를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'liveness probe가 실패하면 컨테이너를 재시작해 교착 상태 등에서 복구한다. readiness probe가 실패하면 컨테이너를 재시작하지 않고 Service 엔드포인트에서 빼 트래픽을 보내지 않는다. liveness가 DB 같은 외부 의존성까지 검사하면 외부 장애 때 모든 Pod가 연쇄 재시작되고, 시작이 느린 앱에 초기 대기 시간을 짧게 주면 시작 중에 계속 재시작된다(startup probe로 해결).', 'ADVANCED', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'liveness probe 실패 시 재시작함을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'readiness probe 실패 시 트래픽에서 제외함을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '외부 의존성 검사로 인한 연쇄 재시작, 시작 중 재시작 반복 등 잘못된 설정의 문제를 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'readiness probe가 실패하면 컨테이너가 재시작된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [45] 앱 개발 > 안드로이드 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '앱 개발' AND p.parent_id IS NULL AND c.name = '안드로이드' ORDER BY c.id LIMIT 1);
SET @content = '안드로이드의 4대 컴포넌트를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'Activity는 사용자와 상호작용하는 화면, Service는 화면 없이 백그라운드 작업을 수행하는 컴포넌트, BroadcastReceiver는 시스템이나 앱의 이벤트(배터리 부족, 부팅 완료 등)를 받는 컴포넌트, ContentProvider는 앱 간 데이터를 공유하는 컴포넌트다. 컴포넌트끼리는 Intent로 연결한다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'Activity를 설명한다' AS content, 25 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'Service를 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'BroadcastReceiver를 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP4', 'ContentProvider를 설명한다', 25, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'Service는 기본적으로 별도의 스레드에서 실행된다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [45] 꼬리 질문 (출제 조건: KP2)
SET @content = '안드로이드 Service에서 오래 걸리는 작업을 그대로 실행하면 어떤 문제가 생기고, 어떻게 처리해야 하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'Service는 기본적으로 메인(UI) 스레드에서 실행되므로 오래 걸리는 작업을 그대로 하면 화면이 멈추고 ANR이 발생한다. 작업은 별도 스레드나 코루틴에서 실행하고, 보장된 백그라운드 작업은 WorkManager를 쓴다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '메인 스레드에서 실행되어 ANR 위험이 있음을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '별도 스레드·코루틴 또는 WorkManager로 처리함을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [46] 앱 개발 > 코틀린 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '앱 개발' AND p.parent_id IS NULL AND c.name = '코틀린' ORDER BY c.id LIMIT 1);
SET @content = '코틀린의 null 안정성(null safety) 기능을 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '코틀린은 null이 될 수 있는 타입(String?)과 될 수 없는 타입(String)을 구분하고, 컴파일 시점에 null 검사를 강제한다. 안전 호출 연산자 ?.는 값이 null이면 null을 반환하고, 엘비스 연산자 ?:는 왼쪽이 null일 때 기본값을 쓴다. !!는 null이면 NullPointerException을 던지므로 피한다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'nullable·non-null 타입 구분과 컴파일 타임 검사를 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', '?. 와 ?: 연산자를 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '!!는 NPE를 던질 수 있어 피해야 함을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', '코틀린에서는 어떤 경우에도 NullPointerException이 발생하지 않는다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [46] 꼬리 질문 (출제 조건: KP2)
SET @content = '코틀린에서 user?.address?.city ?: "미정" 코드가 어떻게 동작하는지 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, 'user나 address가 null이면 안전 호출이 그 자리에서 null을 반환하고 나머지 체인은 실행되지 않는다. 최종 결과가 null이면 엘비스 연산자가 기본값 "미정"을 반환하고, 모두 null이 아니면 city 값을 반환한다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '안전 호출은 중간에 null이면 null을 반환함을 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', '엘비스 연산자는 왼쪽이 null일 때 오른쪽 기본값을 씀을 설명한다', 50, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [47] 앱 개발 > 코틀린 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '앱 개발' AND p.parent_id IS NULL AND c.name = '코틀린' ORDER BY c.id LIMIT 1);
SET @content = '코틀린 코루틴이 스레드와 어떻게 다르고, suspend 함수는 어떻게 동작하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, '코루틴은 스레드 위에서 실행되는 가벼운 작업 단위로, 스레드보다 훨씬 적은 비용으로 수천 개를 만들 수 있다. suspend 함수는 실행 중 대기가 필요할 때 스레드를 막지 않고 중단한 뒤 스레드를 다른 작업에 넘기고, 나중에 이어서 재개한다(컴파일러가 continuation 기반 상태 머신으로 바꾼다). Dispatcher로 실행할 스레드를 고르고, 구조적 동시성으로 취소를 관리한다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '코루틴은 스레드 위에서 실행되는 가벼운 작업 단위임을 설명한다' AS content, 30 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'suspend 함수는 스레드를 막지 않고 중단 후 재개함을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', 'Dispatcher나 구조적 동시성을 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'suspend 함수는 호출될 때마다 새 스레드를 만든다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [48] 앱 개발 > 스위프트 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '앱 개발' AND p.parent_id IS NULL AND c.name = '스위프트' ORDER BY c.id LIMIT 1);
SET @content = 'Swift에서 struct와 class의 차이를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'struct는 값 타입이라 대입하거나 전달할 때 복사되고, class는 참조 타입이라 같은 인스턴스를 공유한다. 상속, deinit, 참조 카운팅(ARC)은 class에만 있다. Swift에서는 공유가 필요하지 않으면 struct를 기본으로 쓴다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'struct는 값 타입으로 복사됨을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'class는 참조 타입으로 공유됨을 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '상속 등 class에만 있는 기능을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [48] 꼬리 질문 (출제 조건: KP2)
SET @content = 'Swift의 ARC에서 강한 참조 순환(retain cycle)이 무엇이고 어떻게 해결하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '두 클래스 인스턴스가 서로를 강하게 참조하면 참조 카운트가 0이 되지 않아 메모리에서 해제되지 않는다. 한쪽 참조를 weak(nil이 될 수 있음)나 unowned로 선언해 순환을 끊고, 클로저에서 self를 캡처할 때는 [weak self]를 쓴다.', 'BEGINNER', true,
       @question_id, 1, 'KP2' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '서로 강하게 참조해 카운트가 0이 되지 않는 누수를 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'weak 또는 unowned로 순환을 끊음을 설명한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', '클로저 캡처에서 [weak self]를 씀을 설명한다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [49] 앱 개발 > 앱 생명주기 (BEGINNER)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '앱 개발' AND p.parent_id IS NULL AND c.name = '앱 생명주기' ORDER BY c.id LIMIT 1);
SET @content = '안드로이드 Activity 생명주기의 주요 콜백을 순서대로 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'onCreate(초기화) → onStart(화면에 보임) → onResume(사용자와 상호작용) 순서로 시작하고, 다른 화면이 앞에 오면 onPause(포커스 잃음) → onStop(화면에서 사라짐)이 호출되며, 종료될 때 onDestroy가 호출된다.', 'BEGINNER', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'onCreate → onStart → onResume 순서를 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'onPause → onStop → onDestroy 순서를 설명한다', 40, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '각 단계에서 할 일의 예를 든다', 20, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

-- [49] 꼬리 질문 (출제 조건: KP3)
SET @content = '안드로이드에서 화면을 회전하면 Activity에 어떤 일이 일어나고, 입력 중이던 데이터를 어떻게 유지하나요?';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active,
                       parent_question_id, follow_up_order, trigger_criterion_code)
SELECT @category_id, 'TECHNICAL', @content, '화면 회전 같은 구성 변경이 일어나면 Activity가 파괴되고 다시 생성된다(onDestroy 후 onCreate). 데이터는 구성 변경에도 유지되는 ViewModel에 두고, 작은 UI 상태는 onSaveInstanceState나 SavedStateHandle로 저장했다가 복원한다.', 'BEGINNER', true,
       @question_id, 1, 'KP3' FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE parent_question_id = @question_id AND content = @content);
SET @follow_up_id = (SELECT id FROM questions WHERE parent_question_id = @question_id AND content = @content ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @follow_up_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, 'Activity가 파괴된 뒤 다시 생성됨을 설명한다' AS content, 40 AS weight, NULL AS penalty
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP2', 'ViewModel로 데이터를 유지함을 설명한다', 30, NULL
    UNION ALL SELECT @follow_up_id, 'KEY_POINT', 'KP3', 'onSaveInstanceState 등으로 상태를 저장함을 설명한다', 30, NULL
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @follow_up_id);

-- [50] 앱 개발 > 앱 생명주기 (INTERMEDIATE)
SET @category_id = (SELECT c.id FROM categories c JOIN categories p ON c.parent_id = p.id WHERE p.name = '앱 개발' AND p.parent_id IS NULL AND c.name = '앱 생명주기' ORDER BY c.id LIMIT 1);
SET @content = 'iOS 앱의 생명주기 상태(Not Running, Inactive, Active, Background, Suspended)를 설명해 주세요.';
INSERT INTO questions (category_id, type, content, model_answer, difficulty, is_active)
SELECT @category_id, 'TECHNICAL', @content, 'Not Running은 실행되지 않았거나 종료된 상태, Inactive는 포그라운드에 있지만 이벤트를 받지 않는 상태(전화 수신, 상태 전환 중), Active는 포그라운드에서 이벤트를 처리하는 상태, Background는 백그라운드에서 짧게 코드를 실행하는 상태, Suspended는 메모리에 남아 있지만 코드를 실행하지 않는 상태로 메모리가 부족하면 시스템이 종료한다. 전환 시 sceneDidEnterBackground 같은 콜백이 호출된다.', 'INTERMEDIATE', true FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL);
SET @question_id = (SELECT id FROM questions WHERE category_id = @category_id AND content = @content AND parent_question_id IS NULL ORDER BY id LIMIT 1);
INSERT INTO question_criteria (question_id, kind, code, content, weight, penalty)
SELECT * FROM (
    SELECT @question_id AS question_id, 'KEY_POINT' AS kind, 'KP1' AS code, '다섯 가지 상태를 각각 설명한다' AS content, 50 AS weight, NULL AS penalty
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP2', 'Background와 Suspended의 차이를 설명한다', 30, NULL
    UNION ALL SELECT @question_id, 'KEY_POINT', 'KP3', '상태 전환 콜백을 설명한다', 20, NULL
    UNION ALL SELECT @question_id, 'MISCONCEPTION', 'MC1', 'Suspended 상태의 앱도 백그라운드에서 계속 코드를 실행한다', NULL, 15
) AS t
WHERE NOT EXISTS (SELECT 1 FROM question_criteria WHERE question_id = @question_id);

COMMIT;
