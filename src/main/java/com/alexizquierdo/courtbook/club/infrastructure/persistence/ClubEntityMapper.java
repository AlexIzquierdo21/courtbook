package com.alexizquierdo.courtbook.club.infrastructure.persistence;

import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toSet;

final class ClubEntityMapper {

    private ClubEntityMapper() {
    }

    static ClubEntity toEntity(Club club) {
        return new ClubEntity(
                club.getId().value(),
                club.getName(),
                club.getAddress(),
                club.getOpeningHours().opens(),
                club.getOpeningHours().closes(),
                club.getPeakWindows().stream()
                        .flatMap(window -> window.days().stream()
                                .map(day -> new PeakWindowEntity(day, window.from(), window.to())))
                        .toList()
        );
    }

    static Club toDomain(ClubEntity entity) {
        return Club.restore(
                ClubId.of(entity.getId()),
                entity.getName(),
                entity.getAddress(),
                new OpeningHours(entity.getOpensAt(), entity.getClosesAt()),
                toPeakWindows(entity.getPeakWindows())
        );
    }

    // Undoes the one-row-per-day split: days with the same hours are one window again.
    // Sorted here because the table has no order: windows come back from Monday to Sunday.
    private static List<PeakWindow> toPeakWindows(List<PeakWindowEntity> rows) {
        record Hours(LocalTime from, LocalTime to) {
        }
        Map<Hours, Set<DayOfWeek>> daysByHours = rows.stream()
                .sorted(Comparator.comparing(PeakWindowEntity::getDayOfWeek)
                        .thenComparing(PeakWindowEntity::getFromTime))
                .collect(groupingBy(row -> new Hours(row.getFromTime(), row.getToTime()), LinkedHashMap::new,
                        mapping(PeakWindowEntity::getDayOfWeek, toSet())));
        return daysByHours.entrySet().stream()
                .map(entry -> new PeakWindow(entry.getValue(), entry.getKey().from(), entry.getKey().to()))
                .toList();
    }
}
