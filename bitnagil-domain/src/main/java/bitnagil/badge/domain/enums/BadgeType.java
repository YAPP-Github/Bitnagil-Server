package bitnagil.badge.domain.enums;

import bitnagil.enums.EnumType;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 활동 뱃지 종류입니다. 새 뱃지를 추가할 때는 이 enum에 상수만 추가하면 되고, 발급 로직({@code BadgeService})은
 * 수정할 필요가 없습니다. 단, 발급 가능한 뱃지가 늘어 한 달 획득 개수 상한이 커지면
 * 집계 칭호({@code BadgeTier})에 해당 개수의 칭호를 함께 추가해야 합니다.
 */
@RequiredArgsConstructor
@Getter
public enum BadgeType implements EnumType {
    MOTIVATION_EXPERT(
        "의욕 전문가",
        "점점 감정에\n솔직해지고 계시네요!",
        BadgeTriggerAction.EMOTION_MARBLE_SELECT,
        3,
        "badge_motivation.png",
        "badge_motivation_multi.png"),
    CHECK_EXPERT(
        "체크 전문가",
        "큰 성취를\n이루셨군요, 대단해요!",
        BadgeTriggerAction.ROUTINE_COMPLETE,
        1,
        "badge_check.png",
        "badge_check_multi.png"),
    OUTING_EXPERT(
        "외출 전문가",
        "덕분에 도시가\n개선되고 있어요!",
        BadgeTriggerAction.REPORT_REGISTER,
        1,
        "badge_reporter.png",
        "badge_reporter_multi.png"),
    // RESERVE_EXPERT는 획득 0개일 때만 단독 표시되어 multi 분기를 절대 타지 않으므로, multi 이미지도 동일 key로 둔다.
    RESERVE_EXPERT(
        "예비 전문가",
        "오늘, 작은 변화를\n만들어볼까요?",
        null,
        0,
        "badge_empty.png",
        "badge_empty.png"),
    ;

    private final String title;
    private final String description;
    private final BadgeTriggerAction triggerAction;
    private final int threshold;
    private final String imageKey;
    private final String multiImageKey;

    /**
     * 주어진 행동으로 발급 대상이 되는 뱃지 목록을 반환합니다. (RESERVE_EXPERT처럼 트리거가 없는 뱃지는 제외)
     * action이 null이면 항상 빈 리스트 — RESERVE_EXPERT의 triggerAction(null)과 우연히 매칭되는 것을 막는다.
     */
    public static List<BadgeType> grantableByAction(BadgeTriggerAction action) {
        if (action == null) {
            return List.of();
        }
        return Arrays.stream(values())
            .filter(type -> type.triggerAction == action)
            .toList();
    }
}
