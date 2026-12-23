package com.alexizquierdo.courtbook.reservation.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.application.port.in.GetCourtQuery;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.service.SlotCalendar;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetAvailabilityQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.SlotAvailability;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.domain.exception.BookingTooFarInAdvanceException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.service.PricingPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class GetAvailabilityService implements GetAvailabilityQuery {

    private final GetCourtQuery getCourtQuery;
    private final GetClubQuery getClubQuery;
    private final ReservationRepository reservationRepository;
    private final ClockPort clockPort;
    private final BookingRules bookingRules;

    public GetAvailabilityService(GetCourtQuery getCourtQuery, GetClubQuery getClubQuery,
                                  ReservationRepository reservationRepository, ClockPort clockPort,
                                  BookingRules bookingRules) {
        this.getCourtQuery = getCourtQuery;
        this.getClubQuery = getClubQuery;
        this.reservationRepository = reservationRepository;
        this.clockPort = clockPort;
        this.bookingRules = bookingRules;
    }

    // Every slot of the day, free or not. Past slots and those of an inactive court are listed as not free.
    @Override
    public List<SlotAvailability> getAvailability(CourtId courtId, LocalDate date) {
        Court court = getCourtQuery.getCourtById(courtId);
        Club club = getClubQuery.getClubById(court.getClubId());
        LocalDateTime now = clockPort.now();
        if (bookingRules.isTooFarInAdvance(date, now.toLocalDate())) {
            throw new BookingTooFarInAdvanceException(bookingRules.maxAdvanceDays());
        }

        // Nothing is free on a past day, so the database is not asked: MySQL would fail with a negative year
        Set<TimeSlot> booked = date.isBefore(now.toLocalDate()) ? Set.of()
                : reservationRepository.findConfirmedByCourtAndDay(courtId, date).stream()
                        .map(Reservation::getSlot)
                        .collect(Collectors.toSet());
        return new SlotCalendar(club.getOpeningHours(), court.getSlotDuration()).slotsOn(date).stream()
                .map(slot -> new SlotAvailability(slot,
                        court.isActive() && slot.start().isAfter(now) && !booked.contains(slot),
                        PricingPolicy.priceFor(court, club, slot),
                        club.isPeak(slot.start())))
                .toList();
    }
}
