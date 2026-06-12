package com.yumyum.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// S3Client/S3Presigner Bean은 access-key/secret-key가 비어있으면 생성에 실패하므로
// 컨텍스트 로딩용 더미 값을 제공 (실제 S3 호출은 발생하지 않음)
@SpringBootTest(properties = {
        "aws.s3.access-key=test-access-key",
        "aws.s3.secret-key=test-secret-key",
        "aws.s3.bucket=test-bucket"
})
class BackendApplicationTests {

    @Test
    void contextLoads() {
    }

}
