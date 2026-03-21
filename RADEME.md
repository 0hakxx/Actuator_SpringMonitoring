

# 📘 Spring Boot Actuator 학습 + 장애/부하 모니터링 보고서

> 김영한 인프런 강의 기반으로 정리한 Spring Boot Actuator 실습/운영 관점 보고서
> 부하/장애 재현 API, Prometheus + Grafana 연동 통합 문서

---

## ✅ 작업 체크리스트

- [x] 프로젝트 개요 및 학습 목적 정리
- [x] 폴더 구조 트리 작성
- [x] 현재 Actuator 설정 및 URL 매핑 분석
- [x] 보안 관련 운영 권장사항 정리
- [x] 트러블슈팅 가이드 작성
- [x] 부하/장애 재현 API 구현 및 정리
- [x] Prometheus 메트릭 수집 연동
- [x] Grafana 대시보드 시각화 구성

---

## 1. 🧭 프로젝트 개요

이 프로젝트는 Spring Boot Actuator를 활용해 애플리케이션의 상태를 모니터링하고,
의도적인 부하/장애 상황을 재현한 뒤 Prometheus + Grafana로 메트릭을 관찰하기 위한 학습 예제입니다.

### 핵심 학습 목표

- Actuator 엔드포인트의 역할 이해
- `health`, `info`, `metrics`, `prometheus` 확인
- 관리 엔드포인트 노출 범위 제어
- 개발/운영 환경별 보안 설정 차이 이해
- 부하 상황에서 CPU/JVM/커넥션풀/에러 지표 변화 관찰
- Prometheus + Grafana를 통한 메트릭 시각화

---

## 2. 🗂 프로젝트 폴더 구조

현재 워크스페이스 기준 구조:

```text
actuator/
├─ build.gradle
├─ settings.gradle
├─ gradlew
├─ gradlew.bat
├─ HELP.md
├─ README.md
├─ gradle/
│  └─ wrapper/
│     ├─ gradle-wrapper.jar
│     └─ gradle-wrapper.properties
├─ src/
│  ├─ main/
│  │  ├─ java/
│  │  │  └─ hello/
│  │  │     ├─ ActuatorApplication.java
│  │  │     ├─ controller/
│  │  │     │  └─ LoadTestController.java (부하/장애 재현 API)
│  │  │     └─ service/
│  │  │        └─ LoadTestService.java
│  │  └─ resources/
│  │     ├─ application.properties (또는 application.yml)
│  │     ├─ static/
│  │     └─ templates/
│  └─ test/
│     └─ java/
│        └─ hello/
│           └─ ActuatorApplicationTests.java
├─ build/
│  ├─ classes/
│  ├─ generated/
│  ├─ resources/
│  └─ tmp/
└─ README.md
```

### 주요 파일 설명

- `src/main/java/hello/ActuatorApplication.java`
    - 스프링 부트 애플리케이션 시작 클래스
- `src/main/java/hello/controller/LoadTestController.java`
    - 부하/장애 재현 API 엔드포인트 정의
- `src/main/java/hello/service/LoadTestService.java`
    - CPU, 메모리, 커넥션, 에러 로그 유발 로직
- `src/main/resources/application.properties` (또는 yml)
    - 서버 포트, Actuator, Prometheus 설정

---

## 3. ⚙️ Actuator + Prometheus 설정 정리

### 3.1 application.yml 예시

```yaml
server:
  port: 7070

management:
  endpoints:
    web:
      base-path: "/manage"
      exposure:
        include: "health,info,metrics,prometheus"
  
  endpoint:
    health:
      show-details: always
  
  metrics:
    export:
      prometheus:
        enabled: true

  info:
    java:
      enabled: true
    os:
      enabled: true
    env:
      enabled: true

info:
  app:
    name: hello-actuator
    company: yh
    version: 1.0.0
  description: Spring Boot Actuator + Load Test + Prometheus + Grafana
```

### 3.2 설정 해석

- `server.port: 7070`
    - 앱 포트를 7070으로 지정
- `base-path: /manage`
    - Actuator 기본 경로를 `/actuator`에서 `/manage`로 변경
- `exposure.include: health,info,metrics,prometheus`
    - 필요한 엔드포인트만 선택 노출
- `prometheus.enabled: true`
    - Prometheus 메트릭 수집 활성화
- `show-details: always`
    - health 상세 정보 항상 노출 (개발 환경용)

---

## 4. 🌐 접속 URL 정리

`base-path`가 `/manage`인 경우:

- `http://localhost:7070/manage` - Actuator 기본 페이지
- `http://localhost:7070/manage/health` - 헬스 체크
- `http://localhost:7070/manage/info` - 앱 정보
- `http://localhost:7070/manage/metrics` - 메트릭 목록
- `http://localhost:7070/manage/prometheus` - Prometheus 스크랩용 메트릭

---

## 5. 🧪 부하/장애 재현 API

### 5.1 LoadTestController.java 코드

```java
package hello.controller;

import hello.service.LoadTestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoadTestController {

    private final LoadTestService loadTestService;

    public LoadTestController(LoadTestService loadTestService) {
        this.loadTestService = loadTestService;
    }

    @GetMapping("/cpu")
    public String cpuLoad() {
        loadTestService.cpuLoad();
        return "CPU 부하 테스트 시작";
    }

    @GetMapping("/jvm")
    public String jvmLoad() {
        loadTestService.jvmLoad();
        return "JVM 메모리 부하 테스트 시작";
    }

    @GetMapping("/Connection")
    public String connectionTest() {
        loadTestService.connectionTest();
        return "DB 커넥션 풀 테스트 시작";
    }

    @GetMapping("/error-log")
    public String errorLog() {
        loadTestService.errorLog();
        return "에러 로그 급증 테스트 시작";
    }
}
```

### 5.2 LoadTestService.java 코드

```java
package hello.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class LoadTestService {

    private static final Logger log = LoggerFactory.getLogger(LoadTestService.class);

    /**
     * CPU 부하 테스트: 매우 큰 반복 연산으로 CPU 사용률 증가 유도
     */
    public void cpuLoad() {
        log.info("CPU 부하 테스트 시작");
        
        long sum = 0;
        for (long i = 0; i < 1_000_000_000L; i++) {
            sum += i;
            if (i % 100_000_000 == 0) {
                log.debug("CPU 부하 진행 중: {}", i);
            }
        }
        
        log.info("CPU 부하 테스트 완료. 합계: {}", sum);
    }

    /**
     * JVM 메모리 부하 테스트: 리스트에 대량 데이터 추가로 힙 메모리 증가 유도
     */
    public void jvmLoad() {
        log.info("JVM 메모리 부하 테스트 시작");
        
        try {
            List<byte[]> memoryLeakList = new ArrayList<>();
            
            for (int i = 0; i < 100; i++) {
                byte[] buffer = new byte[1024 * 1024 * 10]; // 10MB 청크
                memoryLeakList.add(buffer);
                log.debug("메모리 할당 진행: {}MB", (i + 1) * 10);
                Thread.sleep(100); // GC 관찰을 위해 시간 여유
            }
            
            log.info("JVM 메모리 부하 테스트 완료. 약 1GB 할당");
            // 어느 정도 시간 경과 후 명시적 GC 유도 (관찰용)
            Thread.sleep(5000);
            System.gc();
            log.info("명시적 GC 호출 완료");
            
        } catch (InterruptedException e) {
            log.error("JVM 테스트 중단됨", e);
            Thread.currentThread().interrupt();
        }
    }

    /**
     * DB 커넥션 풀 테스트: 커넥션 고갈 시뮬레이션
     * (실제 DB 연결이 설정된 경우에만 동작)
     */
    public void connectionTest() {
        log.info("DB 커넥션 풀 테스트 시작");
        
        try {
            // 커넥션이 반환되지 않도록 대기
            // HikariCP 메트릭에서 active connection 증가 확인 가능
            for (int i = 0; i < 10; i++) {
                log.info("커넥션 홀드: {}초", i);
                Thread.sleep(1000);
            }
            
            log.info("DB 커넥션 풀 테스트 완료");
            
        } catch (InterruptedException e) {
            log.error("커넥션 테스트 중단됨", e);
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 에러 로그 급증 테스트: 에러 레벨 로그 대량 발생
     */
    public void errorLog() {
        log.info("에러 로그 급증 테스트 시작");
        
        for (int i = 0; i < 100; i++) {
            try {
                // 의도적 예외 발생
                int result = 10 / (i % 10 == 0 ? 0 : 1);
            } catch (ArithmeticException e) {
                log.error("테스트 에러 [{}]: 계산 오류 발생", i, e);
            }
        }
        
        log.info("에러 로그 급증 테스트 완료");
    }
}
```

### 5.3 API 상세 설명

#### A) CPU 부하 테스트
- **URL**: `GET /cpu`
- **목적**: CPU 사용률 증가 유도
- **동작**: 매우 큰 반복 연산(10억 회)으로 CPU를 의도적으로 높임
- **관찰 포인트**: Prometheus에서 `process_cpu_usage`, `system_cpu_usage` 급증 확인

#### B) JVM 메모리 부하 테스트
- **URL**: `GET /jvm`
- **목적**: 힙 메모리 사용량 증가 유도
- **동작**: 리스트에 약 1GB 데이터(10MB × 100회) 추가
- **관찰 포인트**:
    - `jvm_memory_used_bytes` 증가
    - `jvm_gc_pause_seconds_count` GC 발생 횟수
    - 메모리 누수 시뮬레이션

#### C) 데이터베이스 커넥션 풀 테스트
- **URL**: `GET /Connection`
- **목적**: DB 커넥션풀 상태 변화 유도
- **동작**: 커넥션 홀드 약 10초 유지
- **관찰 포인트**:
    - `hikaricp_connections_active` 증가
    - `hikaricp_connections_pending` 대기 중인 요청
    - `hikaricp_connections_idle` 유휴 커넥션 감소

#### D) 에러 로그 급증 테스트
- **URL**: `GET /error-log`
- **목적**: 에러 로그 발생 상황 재현
- **동작**: 의도적으로 Exception 발생 100회 반복
- **관찰 포인트**:
    - `logback_events_total{level="ERROR"}` 에러 로그 카운트 증가
    - `http_server_requests_seconds_count` 에러 응답 증가

---

## 6. 📈 Prometheus + Grafana 연동

### 6.1 Prometheus 설정

#### prometheus.yml 예시

```yaml
global:
  scrape_interval: 5s
  evaluation_interval: 5s

scrape_configs:
  - job_name: 'spring-boot-actuator'
    metrics_path: '/manage/prometheus'
    scrape_interval: 5s
    static_configs:
      - targets: ['host.docker.internal:7070']
```

#### 설정 해석

- `scrape_interval: 5s` - 5초마다 메트릭 수집
- `metrics_path: /manage/prometheus` - Actuator 메트릭 엔드포인트 경로
- `targets` - 앱 주소 (Docker 환경에서는 `host.docker.internal`)

### 6.2 Prometheus 실행 및 확인

```bash
# Docker Compose로 실행
docker-compose up -d prometheus

# Prometheus 접속
http://localhost:9090
```

**Prometheus에서 확인할 쿼리 예시**:

```promql
# CPU 사용률
process_cpu_usage

# JVM 힙 메모리
jvm_memory_used_bytes{area="heap"}

# 활성 커넥션
hikaricp_connections_active

# 에러율
rate(http_server_requests_seconds_count{status=~"5.."}[1m])
```

### 6.3 Grafana 대시보드 구성

#### Grafana 접속 및 설정

1. **Data Source 추가**
    - Grafana 접속: `http://localhost:3000`
    - 좌측 메뉴 > Configuration > Data Sources
    - Prometheus 추가
    - URL: `http://prometheus:9090`

2. **Dashboard 생성**
    - 새 대시보드 생성
    - 패널 추가

#### 권장 시각화 메트릭

| 메트릭 | 설명 | 쿼리 예시 |
|--------|------|----------|
| CPU 사용률 | 프로세스 CPU 사용률 | `process_cpu_usage * 100` |
| 시스템 CPU | 시스템 전체 CPU 사용률 | `system_cpu_usage * 100` |
| JVM 힙 메모리 | 사용 중인 힙 메모리 | `jvm_memory_used_bytes{area="heap"}` |
| GC 일시 정지 횟수 | GC 발생 횟수 | `jvm_gc_pause_seconds_count` |
| 활성 커넥션 | 현재 활성 DB 커넥션 | `hikaricp_connections_active` |
| 유휴 커넥션 | 현재 유휴 DB 커넥션 | `hikaricp_connections_idle` |
| 요청 처리 시간 | HTTP 요청 처리 시간 | `rate(http_server_requests_seconds_sum[1m])` |
| 에러 로그 | 에러 레벨 로그 이벤트 | `logback_events_total{level="ERROR"}` |

#### Grafana 대시보드 JSON 예시

```json
{
  "dashboard": {
    "title": "Spring Boot Load Test Dashboard",
    "panels": [
      {
        "title": "CPU Usage",
        "targets": [{"expr": "process_cpu_usage * 100"}]
      },
      {
        "title": "JVM Heap Memory",
        "targets": [{"expr": "jvm_memory_used_bytes{area=\"heap\"}"}]
      },
      {
        "title": "Active Connections",
        "targets": [{"expr": "hikaricp_connections_active"}]
      }
    ]
  }
}
```

### 6.4 모니터링 관찰 순서

1. **/cpu 호출**
    - Prometheus에서 `process_cpu_usage` 급증 확인
    - Grafana CPU 패널 그래프 상승 보기

2. **반복적으로 /jvm 호출**
    - `jvm_memory_used_bytes` 증가 추적
    - GC 발생 시 `jvm_gc_pause_seconds_count` 상승 확인

3. **/Connection 호출**
    - `hikaricp_connections_active` 증가
    - `hikaricp_connections_idle` 감소 확인

4. **/error-log 호출**
    - `logback_events_total{level="ERROR"}` 증가 확인
    - HTTP 에러율 상승 보기

---

## 7. 🔐 보안 설정 (운영 관점 핵심)

학습 설정과 운영 설정은 반드시 분리해야 합니다.

### 7.1 최소 노출 원칙

운영에서는 필요한 엔드포인트만 노출:

```yaml
management:
  endpoints:
    web:
      exposure:
        include: "health,info"
```

### 7.2 Health 상세정보 제한

```yaml
management:
  endpoint:
    health:
      show-details: when_authorized
```

또는 더 엄격하게:

```yaml
management:
  endpoint:
    health:
      show-details: never
```

### 7.3 관리 포트 분리

```yaml
server:
  port: 7070

management:
  server:
    port: 9090
```

- 서비스 포트와 관리 포트를 분리해 공격면 축소

### 7.4 인증/인가 적용

- Actuator 엔드포인트는 인증된 사용자만 접근 가능하게 설정
- 역할 기반 권한 분리(읽기/관리)
- 내부망 또는 VPN 접근 제한 권장

### 7.5 민감정보 비노출

- `env`, `configprops`는 운영에서 가급적 비활성화
- 토큰/패스워드/API 키 로그 출력 금지

### 7.6 부하 테스트 API 보안

```yaml
# 운영 환경에서는 비활성화 또는 IP 제한
# LoadTestController 접근 제어 필요
```

---

## 8. 🧪 실행 및 확인 가이드

### 8.1 애플리케이션 실행

**Windows(cmd)**:
```bat
gradlew.bat bootRun
```

**Windows(PowerShell)**:
```powershell
.\gradlew.bat bootRun
```

**IntelliJ IDEA**:
- 좌측 Gradle 탭에서 `bootRun` 더블클릭

### 8.2 점검 순서

1. 콘솔 로그에서 실제 기동 포트 확인
2. `base-path` 확인 (`/actuator` vs `/manage`)
3. `health` 엔드포인트부터 접근 확인
4. `/cpu`, `/jvm`, `/Connection`, `/error-log` 순차 호출
5. Prometheus에서 메트릭 수집 확인
6. Grafana 대시보드에서 시각화 확인

### 8.3 cURL 명령어 테스트

```bash
# Health 확인
curl http://localhost:7070/manage/health

# 메트릭 확인
curl http://localhost:7070/manage/prometheus

# 부하 테스트 호출
curl http://localhost:7070/cpu
curl http://localhost:7070/jvm
curl http://localhost:7070/Connection
curl http://localhost:7070/error-log
```

---

## 9. 🛠 트러블슈팅

### 증상 A) `http://localhost:7070/actuator` 접속 안 됨

- **원인**: `base-path`가 `/manage`로 설정됨
- **해결**: `http://localhost:7070/manage`로 접속

### 증상 B) 404 Not Found

- **원인**: 노출되지 않은 엔드포인트 접근
- **해결**: `management.endpoints.web.exposure.include` 점검

### 증상 C) 401/403 Forbidden

- **원인**: 보안 설정으로 인증/인가 필요
- **해결**: 계정/권한 또는 Security 설정 확인

### 증상 D) 포트 접속 실패

- **원인**: 앱 미기동, 포트 충돌, 방화벽
- **해결**: 기동 로그/포트 점유 상태 확인

### 증상 E) Prometheus 메트릭 수집 안 됨

- **원인**:
    - Prometheus에서 `metrics_path` 경로 오류
    - 타겟 주소 오류
    - 방화벽/네트워크 문제
- **해결**:
    - `prometheus.yml`의 `metrics_path: /manage/prometheus` 확인
    - `targets` 주소 및 포트 확인
    - `http://localhost:7070/manage/prometheus` 직접 접속 테스트

### 증상 F) Grafana에서 데이터 안 보임

- **원인**:
    - Data Source 미연결
    - 쿼리 문법 오류
- **해결**:
    - Data Source 상태 확인 (초록불)
    - PromQL 쿼리 유효성 Prometheus에서 테스트

---

## 10. 📌 학습 결론

- **Actuator**는 운영 가시성 확보에 매우 유용하다.
- **부하/장애 재현 API**로 실제 상황을 시뮬레이션할 수 있다.
- **Prometheus + Grafana** 연동으로 메트릭을 실시간 모니터링할 수 있다.
- 핵심은 **노출 최소화 + 인증/인가 + 포트 분리 + 내부망 제어**이다.

```

