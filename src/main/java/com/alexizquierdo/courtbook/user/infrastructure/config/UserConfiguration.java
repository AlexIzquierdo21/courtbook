package com.alexizquierdo.courtbook.user.infrastructure.config;

import com.alexizquierdo.courtbook.shared.application.port.out.ClockPort;
import com.alexizquierdo.courtbook.user.application.port.in.AcceptAdminInvitationUseCase;
import com.alexizquierdo.courtbook.user.application.port.in.BootstrapAdminUseCase;
import com.alexizquierdo.courtbook.user.application.port.in.GetUserQuery;
import com.alexizquierdo.courtbook.user.application.port.in.InviteAdminUseCase;
import com.alexizquierdo.courtbook.user.application.port.in.RegisterUserUseCase;
import com.alexizquierdo.courtbook.user.application.port.out.AdminInvitationRepository;
import com.alexizquierdo.courtbook.user.application.port.out.InvitationNotifier;
import com.alexizquierdo.courtbook.user.application.port.out.InvitationTokenGenerator;
import com.alexizquierdo.courtbook.user.application.port.out.PasswordHasher;
import com.alexizquierdo.courtbook.user.application.port.out.UserRepository;
import com.alexizquierdo.courtbook.user.application.usecase.AcceptAdminInvitationService;
import com.alexizquierdo.courtbook.user.application.usecase.BootstrapAdminService;
import com.alexizquierdo.courtbook.user.application.usecase.GetUserService;
import com.alexizquierdo.courtbook.user.application.usecase.InviteAdminService;
import com.alexizquierdo.courtbook.user.application.usecase.RegisterUserService;
import com.alexizquierdo.courtbook.user.infrastructure.bootstrap.AdminBootstrapRunner;
import com.alexizquierdo.courtbook.user.infrastructure.bootstrap.BootstrapAdminProperties;
import com.alexizquierdo.courtbook.user.infrastructure.notification.LoggingInvitationNotifier;
import com.alexizquierdo.courtbook.user.infrastructure.persistence.AdminInvitationPersistenceAdapter;
import com.alexizquierdo.courtbook.user.infrastructure.persistence.SpringDataAdminInvitationRepository;
import com.alexizquierdo.courtbook.user.infrastructure.persistence.SpringDataUserRepository;
import com.alexizquierdo.courtbook.user.infrastructure.persistence.UserPersistenceAdapter;
import com.alexizquierdo.courtbook.user.infrastructure.security.BCryptPasswordHasher;
import com.alexizquierdo.courtbook.user.infrastructure.security.SecureRandomTokenGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Duration;

// TransactionTemplate over @Transactional: explicit transaction boundary, no proxies, decorators stays plain classes
@Configuration
@EnableConfigurationProperties(BootstrapAdminProperties.class)
public class UserConfiguration {

    @Bean
    PasswordHasher passwordHasher() {
        return new BCryptPasswordHasher();
    }

    @Bean
    UserRepository userRepository(SpringDataUserRepository springDataUserRepository, ClockPort clock) {
        return new UserPersistenceAdapter(springDataUserRepository, clock);
    }

    @Bean
    RegisterUserUseCase registerUserUseCase(UserRepository userRepository,
                                            PasswordHasher passwordHasher,
                                            PlatformTransactionManager txManager) {
        RegisterUserService registerUserService = new RegisterUserService(userRepository, passwordHasher);
        return new TransactionalRegisterUserUseCase(registerUserService, txManager);
    }

    @Bean
    GetUserQuery getUserQuery(UserRepository userRepository, PlatformTransactionManager txManager) {
        return new TransactionalGetUserQuery(new GetUserService(userRepository), txManager);
    }

    @Bean
    BootstrapAdminUseCase bootstrapAdminUseCase(UserRepository userRepository,
                                                PasswordHasher passwordHasher,
                                                PlatformTransactionManager txManager) {
        return new TransactionalBootstrapAdminUseCase(new BootstrapAdminService(userRepository, passwordHasher), txManager);
    }

    @Bean
    AdminInvitationRepository adminInvitationRepository(SpringDataAdminInvitationRepository repository) {
        return new AdminInvitationPersistenceAdapter(repository);
    }

    @Bean
    InvitationTokenGenerator invitationTokenGenerator() {
        return new SecureRandomTokenGenerator();
    }

    @Bean
    InvitationNotifier invitationNotifier() {
        return new LoggingInvitationNotifier();
    }

    @Bean
    InviteAdminUseCase inviteAdminUseCase(UserRepository userRepository,
                                          AdminInvitationRepository adminInvitationRepository,
                                          InvitationTokenGenerator invitationTokenGenerator,
                                          InvitationNotifier invitationNotifier,
                                          ClockPort clock,
                                          @Value("${courtbook.invitation-ttl}") Duration invitationTtl,
                                          PlatformTransactionManager txManager) {
        InviteAdminService service = new InviteAdminService(userRepository, adminInvitationRepository,
                invitationTokenGenerator, invitationNotifier, clock, invitationTtl);
        return new TransactionalInviteAdminUseCase(service, txManager);
    }

    @Bean
    AcceptAdminInvitationUseCase acceptAdminInvitationUseCase(UserRepository userRepository,
                                                              AdminInvitationRepository adminInvitationRepository,
                                                              InvitationTokenGenerator invitationTokenGenerator,
                                                              PasswordHasher passwordHasher,
                                                              ClockPort clock,
                                                              PlatformTransactionManager txManager) {
        AcceptAdminInvitationService service = new AcceptAdminInvitationService(userRepository,
                adminInvitationRepository, invitationTokenGenerator, passwordHasher, clock);
        return new TransactionalAcceptAdminInvitationUseCase(service, txManager);
    }

    @Bean
    AdminBootstrapRunner adminBootstrapRunner(BootstrapAdminUseCase bootstrapAdminUseCase,
                                              BootstrapAdminProperties properties) {
        return new AdminBootstrapRunner(bootstrapAdminUseCase, properties);
    }
}
