package bitnagil.badge.service;

import bitnagil.badge.domain.Badge;
import bitnagil.badge.domain.enums.BadgeTier;
import bitnagil.badge.domain.enums.BadgeType;
import bitnagil.badge.dto.response.BadgeResponse;
import bitnagil.badge.dto.response.MonthlyBadgeResponse;
import bitnagil.storage.StorageUrlResolver;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class BadgeMapper {

    private final StorageUrlResolver storageUrlResolver;

    public BadgeResponse toBadgeResponse(Badge badge, boolean multi) {
        BadgeType type = badge.getBadgeType();
        return BadgeResponse.builder()
            .badgeType(type)
            .imageUrl(storageUrlResolver.toPublicUrl(multi ? type.getMultiImageKey() : type.getImageKey()))
            .acquiredAt(badge.getCreatedAt())
            .build();
    }

    // 획득한 뱃지가 하나도 없을 때 보여줄 기본 뱃지("예비 전문가")
    public BadgeResponse toReserveDefaultResponse() {
        BadgeType type = BadgeType.RESERVE_EXPERT;
        return BadgeResponse.builder()
            .badgeType(type)
            .imageUrl(storageUrlResolver.toPublicUrl(type.getImageKey()))
            .acquiredAt(null)
            .build();
    }

    /**
     * 그 달 획득 뱃지 목록을 대표 칭호(badgeTitle/badgeDescription) + 아이콘 목록(badges)으로 묶습니다.
     * badges[] 항목은 아이콘 표시용이라 title/description을 담지 않으므로, 대표 칭호는 원본
     * {@link Badge}/{@link BadgeType}에서 직접 계산합니다: 0개=예비 전문가, 1개=그 뱃지 자체,
     * 2개 이상=집계 칭호({@link BadgeTier}). 2개 이상일 때는 badges[]의 각 아이콘도
     * {@link BadgeType#getMultiImageKey()} 버전으로 바뀝니다(여러 개가 함께 보이는 전용 이미지).
     */
    public MonthlyBadgeResponse toMonthlyBadgeResponse(List<Badge> monthlyBadges) {
        if (monthlyBadges.isEmpty()) {
            BadgeType reserve = BadgeType.RESERVE_EXPERT;
            return MonthlyBadgeResponse.builder()
                .badgeTitle(reserve.getTitle())
                .badgeDescription(reserve.getDescription())
                .badges(List.of(toReserveDefaultResponse()))
                .build();
        }

        String badgeTitle;
        String badgeDescription;
        boolean multi = monthlyBadges.size() >= 2;
        if (monthlyBadges.size() == 1) {
            BadgeType type = monthlyBadges.get(0).getBadgeType();
            badgeTitle = type.getTitle();
            badgeDescription = type.getDescription();
        } else {
            BadgeTier tier = BadgeTier.from(monthlyBadges.size());
            badgeTitle = tier.getTitle();
            badgeDescription = tier.getDescription();
        }

        return MonthlyBadgeResponse.builder()
            .badgeTitle(badgeTitle)
            .badgeDescription(badgeDescription)
            .badges(monthlyBadges.stream().map(badge -> toBadgeResponse(badge, multi)).toList())
            .build();
    }
}
