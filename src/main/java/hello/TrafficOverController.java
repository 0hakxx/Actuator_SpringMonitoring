package hello;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.datasource.DataSourceUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@RestController
@Slf4j
public class TrafficOverController {
    @Autowired
    DataSource dataSource;

    @GetMapping("/cpu")
    public String cpu() {
        log.info("cpu 과부하 요청 테스트");
        long value = 0;
        for(int i=0; i<1000000000000L; i++){
            value++;
        }
        return "OK" + value;
    }

    private List<String> list = new ArrayList<>();

    @GetMapping("/jvm")
    public String jvm() {
        log.info("jvm 과부하 요청 테스트");
        for(int i=0; i < 1000000; i++){
            list.add(String.valueOf(i));
        }
        return "OK";
    }

    // Connection Pool 고갈 테스트 추가
    @GetMapping("/Connection")
    public String connection() throws SQLException {
        log.info("JDBC 커넥션 풀 테스트");
        Connection connection = dataSource.getConnection();
        return "ok";
    }
    // 에러 로그 급장
    @GetMapping("/error-log")
    public String errorLog() {
        log.error("error-log");
        return "ok";
    }
}
