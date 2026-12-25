package bitnagil.storage;

import static org.assertj.core.api.Assertions.assertThat;

import bitnagil.badge.domain.enums.BadgeType;
import bitnagil.badge.service.BadgeMapper;
import bitnagil.emotionMarble.domain.enums.EmotionMarbleType;
import bitnagil.emotionMarble.service.EmotionMarbleMapper;
import java.util.Arrays;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ImageUrlCompatibilityTest {

    private static final String AWS = "https://bitnagil-s3.s3.ap-northeast-2.amazonaws.com";
    private static final String NCP = "https://kr.object.ncloudstorage.com/bitnagil-s3";

    @Test
    @DisplayName("AWS 주소를 쓰면 기존에 하드코딩되어 있던 URL과 같다")
    void keepsAwsUrls() {
        StorageUrlResolver resolver = new StorageUrlResolver(AWS);

        assertThat(new BadgeMapper(resolver).toReserveDefaultResponse().getImageUrl())
            .isEqualTo(AWS + "/badge_empty.png");
        assertThat(new EmotionMarbleMapper(resolver).toEmotionMarbleTypeResponse(EmotionMarbleType.CALM).getImageUrl())
            .isEqualTo(AWS + "/marble_calm.png");
    }

    @Test
    @DisplayName("base-url을 바꾸면 NCP 주소로 내려가고, 끝의 슬래시는 중복되지 않는다")
    void switchesToNcpUrls() {
        StorageUrlResolver resolver = new StorageUrlResolver(NCP + "/");

        assertThat(new EmotionMarbleMapper(resolver).toEmotionMarbleTypeResponse(EmotionMarbleType.CALM).getImageUrl())
            .isEqualTo(NCP + "/marble_calm.png");
    }

    @Test
    @DisplayName("enum에는 스토리지 주소 없이 key만 있다")
    void enumsHoldKeysOnly() {
        Stream<String> badgeKeys = Arrays.stream(BadgeType.values())
            .flatMap(type -> Stream.of(type.getImageKey(), type.getMultiImageKey()));
        Stream<String> marbleKeys = Arrays.stream(EmotionMarbleType.values())
            .flatMap(type -> Stream.of(type.getHomeMarbleImageKeyV1(), type.getHomeMarbleImageKeyV2(),
                type.getMarbleImageKey(), type.getActivityLogImageKey()));

        assertThat(Stream.concat(badgeKeys, marbleKeys)).hasSize(32).allMatch(key -> key.matches("[a-z0-9_]+\\.png"));
    }
}
