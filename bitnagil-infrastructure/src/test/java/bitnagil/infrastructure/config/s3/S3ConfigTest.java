package bitnagil.infrastructure.config.s3;

import static org.assertj.core.api.Assertions.assertThat;

import com.amazonaws.HttpMethod;
import com.amazonaws.services.s3.AmazonS3Client;
import java.net.URL;
import java.util.Date;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class S3ConfigTest {

    @Test
    @DisplayName("endpoint가 없으면 기존처럼 AWS S3를 사용한다")
    void usesAwsByDefault() {
        AmazonS3Client client = client("ap-northeast-2", "");

        assertThat(client.getUrl("bitnagil-s3", "a.png"))
            .hasToString("https://bitnagil-s3.s3.ap-northeast-2.amazonaws.com/a.png");
    }

    @Test
    @DisplayName("endpoint가 있으면 NCP Object Storage 주소와 리전으로 서명한다")
    void usesCustomEndpoint() {
        AmazonS3Client client = client("kr-standard", "https://kr.object.ncloudstorage.com");

        URL url = client.generatePresignedUrl(
            "bitnagil-s3", "report/a.png", new Date(System.currentTimeMillis() + 60_000), HttpMethod.PUT);

        assertThat(url.getHost()).isEqualTo("kr.object.ncloudstorage.com");
        assertThat(url.getPath()).isEqualTo("/bitnagil-s3/report/a.png");
        assertThat(url.getQuery()).contains("X-Amz-Algorithm=AWS4-HMAC-SHA256").contains("kr-standard%2Fs3");
    }

    private AmazonS3Client client(String region, String endpoint) {
        S3Config config = new S3Config();
        ReflectionTestUtils.setField(config, "accessKey", "test-access-key");
        ReflectionTestUtils.setField(config, "secretKey", "test-secret-key");
        ReflectionTestUtils.setField(config, "region", region);
        ReflectionTestUtils.setField(config, "endpoint", endpoint);
        return config.amazonS3Client();
    }
}
