package bitnagil.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 스토리지 객체 key를 클라이언트에 내려줄 공개 URL로 바꿉니다.
 * 스토리지 주소는 환경마다 다르므로 코드에는 key만 두고 storage.public-base-url로 조합합니다.
 */
@Component
public class StorageUrlResolver {

    private final String publicBaseUrl;

    public StorageUrlResolver(
        @Value("${storage.public-base-url:https://bitnagil-s3.s3.ap-northeast-2.amazonaws.com}") String publicBaseUrl
    ) {
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    public String toPublicUrl(String key) {
        return publicBaseUrl + "/" + key;
    }
}
