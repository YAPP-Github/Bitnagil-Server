package bitnagil.emotionMarble.domain.enums;

import bitnagil.enums.EnumType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum EmotionMarbleType implements EnumType {
    CALM("평온함", 5L,
            "home_calm.png",
            "home_calm_v2.png",
            "marble_calm.png",
            "activity_log_calm.png",
            "오늘은 평온하군요~"),
    VITALITY("활기참", 6L,
            "home_vitality.png",
            "home_vitality_v2.png",
            "marble_vitality.png",
            "activity_log_vitality.png",
            "오늘은 활기차군요~"),
    LETHARGY("무기력함", 7L,
            "home_lethargy.png",
            "home_lethargy_v2.png",
            "marble_lethargy.png",
            "activity_log_lethargy.png",
            "오늘은 무기력한가요?"),
    ANXIETY("불안함", 8L,
            "home_anxiety.png",
            "home_anxiety_v2.png",
            "marble_anxiety.png",
            "activity_log_anxiety.png",
            "오늘은 불안한가요?"),
    SATISFACTION("만족함", 9L,
            "home_satisfaction.png",
            "home_satisfaction_v2.png",
            "marble_satisfaction.png",
            "activity_log_satisfaction.png",
            "오늘은 만족하는군요~"),
    FATIGUE("피로함", 10L,
            "home_fatigue.png",
            "home_fatigue_v2.png",
            "marble_fatigue.png",
            "activity_log_fatigue.png",
            "오늘은 피곤한가요?"),
    ;

    private final String description;
    private final Long caseId;
    private final String homeMarbleImageKeyV1;
    private final String homeMarbleImageKeyV2;
    private final String marbleImageKey;
    // 활동일지(월별 감정구슬 조회)에서 사용하는 이미지. 구슬 선택 화면(marbleImageKey)과 시안이 달라 별도로 둔다.
    private final String activityLogImageKey;
    private final String homeMessage;
}
