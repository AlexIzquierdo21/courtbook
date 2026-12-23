package com.alexizquierdo.courtbook.reservation.application.usecase;

import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.application.port.in.GetCourtQuery;
import com.alexizquierdo.courtbook.club.domain.exception.InvalidSlotException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.service.SlotCalendar;
import com.alexizquierdo.courtbook.club.domain.valueobject.TimeSlot;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationCommand;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.out.BookingQuotaLock;
import com.alexizquierdo.courtbook.reservation.application.port.out.NotificationPort;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.domain.exception.BookingTooFarInAdvanceException;
import com.alexizquierdo.courtbook.reservation.domain.exception.CourtInactiveException;
import com.alexizquierdo.courtbook.reservation.domain.exception.MaxActiveReservationsException;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotAlreadyBookedException;
import com.alexizquierdo.courtbook.reservation.domain.exception.SlotInPastException;
import com.alexizquierdo.courtbook.reservation.domain.model.Reservation;
import com.alexizquierdo.courtbook.reservation.domain.service.PricingPolicy;
import com.alexizquierdo.courtbook.reservation.domain.valueobject.BookingRules;
import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class CreateReservationService implements CreateReservationUseCase {

    private static final System.Logger LOG = System.getLogger(CreateReservationService.class.getName());

    private final GetUserQuery getUserQuery;
    private final GetCourtQuery getCourtQuery;
    private final GetClubQuery getClubQuery;
    private final ReservationRepository reservationRepository;
    private final BookingQuotaLock bookingQuotaLock;
    private final NotificationPort notificationPort;
    private final ClockPort clockPort;
    private final BookingRules bookingRules;

    public CreateReservationService(GetUserQuery getUserQuery, GetCourtQuery getCourtQuery, GetClubQuery getClubQuery,
                                    ReservationRepository reservationRepository, BookingQuotaLock bookingQuotaLock,
                                    NotificationPort notificationPort, ClockPort clockPort, BookingRules bookingRules) {
        this.getUserQuery = getUserQuery;
        this.getCourtQuery = getCourtQuery;
        this.getClubQuery = getClubQuery;
        this.reservationRepository = reservationRepository;
        this.bookingQuotaLock = bookingQuotaLock;
        this.notificationPort = notificationPort;
        this.clockPort = clockPort;
        this.bookingRules = bookingRules;
    }

    @Override
    public Reservation createReservation(CreateReservationCommand command) {
        UserId userId = getUserQuery.getUserById(command.userId()).getId();
        Court court = getCourtQuery.getCourtById(command.courtId());
        Club club = getClubQuery.getClubById(court.getClubId());
        LocalDateTime now = clockPort.now();

        TimeSlot slot = requireBookableSlot(court, club, command.start(), now);

        // Locked before counting: another booking of this user must not slip in between (R4)
        bookingQuotaLock.acquire(userId);
        if (reservationRepository.countActiveByUser(userId, now) >= bookingRules.maxActiveReservations()) {
            throw new MaxActiveReservationsException(bookingRules.maxActiveReservations());
        }
        // Only to answer with a clear error: if two users book at once, the unique index decides (R2, doc 03)
        if (isBooked(court, slot)) {
            throw new SlotAlreadyBookedException(court.getId(), slot.start());
        }

        Money price = PricingPolicy.priceFor(court, club, slot);
        Reservation reservation = reservationRepository.save(
                Reservation.create(court.getId(), userId, slot, price, now));
        notifyConfirmed(reservation);
        return reservation;
    }

    // R1 and R3
    private TimeSlot requireBookableSlot(Court court, Club club, LocalDateTime start, LocalDateTime now) {
        if (!court.isActive()) {
            throw new CourtInactiveException(court.getId());
        }
        // Before working out when the slot ends: that would overflow in the year 999999999
        if (bookingRules.isTooFarInAdvance(start.toLocalDate(), now.toLocalDate())) {
            throw new BookingTooFarInAdvanceException(bookingRules.maxAdvanceDays());
        }
        TimeSlot slot = new TimeSlot(start, start.plus(court.getSlotDuration()));
        if (!new SlotCalendar(club.getOpeningHours(), court.getSlotDuration()).isValidSlot(slot)) {
            throw new InvalidSlotException("Court " + court.getId() + " has no slot starting at " + start);
        }
        if (!start.isAfter(now)) {
            throw new SlotInPastException();
        }
        return slot;
    }

    private boolean isBooked(Court court, TimeSlot slot) {
        LocalDate day = slot.start().toLocalDate();
        return reservationRepository.findConfirmedByCourtAndDay(court.getId(), day).stream()
                .anyMatch(reservation -> reservation.getSlot().equals(slot));
    }

    // The reservation is already saved: a notification that fails must not undo it (R8)
    private void notifyConfirmed(Reservation reservation) {
        try {
            notificationPort.reservationConfirmed(reservation);
        } catch (RuntimeException e) {
            LOG.log(System.Logger.Level.WARNING, "Could not notify confirmed reservation " + reservation.getId(), e);
        }
    }
}
