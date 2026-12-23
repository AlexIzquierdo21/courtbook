package com.alexizquierdo.courtbook.reservation.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.application.port.in.GetCourtQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.CancelReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.in.CreateReservationUseCase;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetAvailabilityQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.GetReservationQuery;
import com.alexizquierdo.courtbook.reservation.application.port.in.ListUserReservationsQuery;
import com.alexizquierdo.courtbook.reservation.application.port.out.BookingQuotaLock;
import com.alexizquierdo.courtbook.reservation.application.port.out.NotificationPort;
import com.alexizquierdo.courtbook.reservation.application.port.out.ReservationRepository;
import com.alexizquierdo.courtbook.reservation.application.usecase.CancelReservationService;
import com.alexizquierdo.courtbook.reservation.application.usecase.CreateReservationService;
import com.alexizquierdo.courtbook.reservation.application.usecase.GetAvailabilityService;
import com.alexizquierdo.courtbook.reservation.application.usecase.GetReservationService;
import com.alexizquierdo.courtbook.reservation.application.usecase.ListUserReservationsService;
import com.alexizquierdo.courtbook.reservation.domain.service.CancellationPolicy;
import com.alexizquierdo.courtbook.reservation.infrastructure.notification.LoggingNotificationAdapter;
import com.alexizquierdo.courtbook.reservation.infrastructure.persistence.BookingQuotaLockAdapter;
import com.alexizquierdo.courtbook.reservation.infrastructure.persistence.ReservationPersistenceAdapter;
import com.alexizquierdo.courtbook.reservation.infrastructure.persistence.SpringDataBookingQuotaRepository;
import com.alexizquierdo.courtbook.reservation.infrastructure.persistence.SpringDataReservationRepository;
import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

// Same transactional decorators as UserConfiguration
@Configuration
@EnableConfigurationProperties(BookingRulesProperties.class)
public class ReservationConfiguration {

    @Bean
    ReservationRepository reservationRepository(SpringDataReservationRepository repository) {
        return new ReservationPersistenceAdapter(repository);
    }

    @Bean
    BookingQuotaLock bookingQuotaLock(SpringDataBookingQuotaRepository repository) {
        return new BookingQuotaLockAdapter(repository);
    }

    @Bean
    NotificationPort notificationPort() {
        return new LoggingNotificationAdapter();
    }

    @Bean
    CreateReservationUseCase createReservationUseCase(GetUserQuery getUserQuery, GetCourtQuery getCourtQuery,
                                                      GetClubQuery getClubQuery,
                                                      ReservationRepository reservationRepository,
                                                      BookingQuotaLock bookingQuotaLock,
                                                      NotificationPort notificationPort, ClockPort clock,
                                                      BookingRulesProperties properties,
                                                      PlatformTransactionManager txManager) {
        CreateReservationService service = new CreateReservationService(getUserQuery, getCourtQuery, getClubQuery,
                reservationRepository, bookingQuotaLock, notificationPort, clock, properties.bookingRules());
        return new TransactionalCreateReservationUseCase(service, txManager);
    }

    @Bean
    CancelReservationUseCase cancelReservationUseCase(GetReservationQuery getReservationQuery,
                                                      ReservationRepository reservationRepository,
                                                      NotificationPort notificationPort, ClockPort clock,
                                                      BookingRulesProperties properties,
                                                      PlatformTransactionManager txManager) {
        CancelReservationService service = new CancelReservationService(getReservationQuery, reservationRepository,
                notificationPort, clock, new CancellationPolicy(properties.bookingRules()));
        return new TransactionalCancelReservationUseCase(service, txManager);
    }

    @Bean
    GetReservationQuery getReservationQuery(ReservationRepository reservationRepository,
                                            PlatformTransactionManager txManager) {
        return new TransactionalGetReservationQuery(new GetReservationService(reservationRepository), txManager);
    }

    @Bean
    ListUserReservationsQuery listUserReservationsQuery(GetUserQuery getUserQuery,
                                                        ReservationRepository reservationRepository, ClockPort clock,
                                                        PlatformTransactionManager txManager) {
        return new TransactionalListUserReservationsQuery(
                new ListUserReservationsService(getUserQuery, reservationRepository, clock), txManager);
    }

    @Bean
    GetAvailabilityQuery getAvailabilityQuery(GetCourtQuery getCourtQuery, GetClubQuery getClubQuery,
                                              ReservationRepository reservationRepository, ClockPort clock,
                                              BookingRulesProperties properties,
                                              PlatformTransactionManager txManager) {
        return new TransactionalGetAvailabilityQuery(new GetAvailabilityService(getCourtQuery, getClubQuery,
                reservationRepository, clock, properties.bookingRules()), txManager);
    }
}
