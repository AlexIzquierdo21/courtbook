package com.alexizquierdo.courtbook.club.infrastructure.config;

import com.alexizquierdo.courtbook.club.application.port.in.CreateClubUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtUseCase;
import com.alexizquierdo.courtbook.club.application.port.in.GetClubQuery;
import com.alexizquierdo.courtbook.club.application.port.in.GetCourtQuery;
import com.alexizquierdo.courtbook.club.application.port.in.ListClubsQuery;
import com.alexizquierdo.courtbook.club.application.port.in.ListCourtsQuery;
import com.alexizquierdo.courtbook.club.application.port.out.ClubRepository;
import com.alexizquierdo.courtbook.club.application.port.out.CourtRepository;
import com.alexizquierdo.courtbook.club.application.usecase.CreateClubService;
import com.alexizquierdo.courtbook.club.application.usecase.CreateCourtService;
import com.alexizquierdo.courtbook.club.application.usecase.DeactivateCourtService;
import com.alexizquierdo.courtbook.club.application.usecase.GetClubService;
import com.alexizquierdo.courtbook.club.application.usecase.GetCourtService;
import com.alexizquierdo.courtbook.club.application.usecase.ListClubsService;
import com.alexizquierdo.courtbook.club.application.usecase.ListCourtsService;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.ClubPersistenceAdapter;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.CourtPersistenceAdapter;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.SpringDataClubRepository;
import com.alexizquierdo.courtbook.club.infrastructure.persistence.SpringDataCourtRepository;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

// Same transactional decorators as UserConfiguration
@Configuration
public class ClubConfiguration {

    @Bean
    ClubRepository clubRepository(SpringDataClubRepository repository) {
        return new ClubPersistenceAdapter(repository);
    }

    @Bean
    CourtRepository courtRepository(SpringDataCourtRepository repository) {
        return new CourtPersistenceAdapter(repository);
    }

    @Bean
    CreateClubUseCase createClubUseCase(GetUserQuery getUserQuery, ClubRepository clubRepository,
                                        PlatformTransactionManager txManager) {
        return new TransactionalCreateClubUseCase(new CreateClubService(getUserQuery, clubRepository), txManager);
    }

    @Bean
    GetClubQuery getClubQuery(ClubRepository clubRepository, PlatformTransactionManager txManager) {
        return new TransactionalGetClubQuery(new GetClubService(clubRepository), txManager);
    }

    @Bean
    ListClubsQuery listClubsQuery(ClubRepository clubRepository, PlatformTransactionManager txManager) {
        return new TransactionalListClubsQuery(new ListClubsService(clubRepository), txManager);
    }

    @Bean
    CreateCourtUseCase createCourtUseCase(GetUserQuery getUserQuery, ClubRepository clubRepository,
                                          CourtRepository courtRepository, PlatformTransactionManager txManager) {
        return new TransactionalCreateCourtUseCase(
                new CreateCourtService(getUserQuery, clubRepository, courtRepository), txManager);
    }

    @Bean
    DeactivateCourtUseCase deactivateCourtUseCase(GetUserQuery getUserQuery, CourtRepository courtRepository,
                                                  PlatformTransactionManager txManager) {
        return new TransactionalDeactivateCourtUseCase(
                new DeactivateCourtService(getUserQuery, courtRepository), txManager);
    }

    @Bean
    GetCourtQuery getCourtQuery(CourtRepository courtRepository, PlatformTransactionManager txManager) {
        return new TransactionalGetCourtQuery(new GetCourtService(courtRepository), txManager);
    }

    @Bean
    ListCourtsQuery listCourtsQuery(CourtRepository courtRepository, PlatformTransactionManager txManager) {
        return new TransactionalListCourtsQuery(new ListCourtsService(courtRepository), txManager);
    }
}
