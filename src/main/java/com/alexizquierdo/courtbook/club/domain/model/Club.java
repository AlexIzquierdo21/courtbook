package com.alexizquierdo.courtbook.club.domain.model;

import com.alexizquierdo.courtbook.club.domain.exception.ClubDomainException;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class Club {

    private final ClubId id;
    private final String name;
    private final String address;
    private final OpeningHours openingHours;
    private final List<PeakWindow> peakWindows;

    private Club(ClubId id, String name, String address, OpeningHours openingHours, List<PeakWindow> peakWindows) {
        this.id = required(id, "Id");
        this.name = requiredText(name, "Name");
        this.address = requiredText(address, "Address");
        this.openingHours = required(openingHours, "Opening hours");
        this.peakWindows = List.copyOf(required(peakWindows, "Peak windows"));
    }

    public static Club create(String name, String address, OpeningHours openingHours, List<PeakWindow> peakWindows) {
        return new Club(ClubId.generate(), name, address, openingHours, peakWindows);
    }

    // Restores a club from persisted data
    public static Club restore(ClubId id, String name, String address,
                               OpeningHours openingHours, List<PeakWindow> peakWindows) {
        return new Club(id, name, address, openingHours, peakWindows);
    }

    // A club without peak windows is always off-peak (R5)
    public boolean isPeak(LocalDateTime dateTime) {
        return peakWindows.stream().anyMatch(window -> window.contains(dateTime));
    }

    public ClubId getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getAddress() {
        return address;
    }

    public OpeningHours getOpeningHours() {
        return openingHours;
    }

    public List<PeakWindow> getPeakWindows() {
        return peakWindows;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Club club)) return false;
        return id.equals(club.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    private static <T> T required(T value, String field) {
        if (value == null) {
            throw new ClubDomainException(field + " cannot be null");
        }
        return value;
    }

    private static String requiredText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ClubDomainException(field + " cannot be blank");
        }
        return value.trim();
    }
}
