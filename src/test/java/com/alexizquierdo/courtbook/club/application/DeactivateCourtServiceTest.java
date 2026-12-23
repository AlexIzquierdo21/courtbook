package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.port.in.DeactivateCourtCommand;
import com.alexizquierdo.courtbook.club.application.usecase.DeactivateCourtService;
import com.alexizquierdo.courtbook.club.domain.exception.CourtNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.shared.domain.Money;
import com.alexizquierdo.courtbook.user.application.InMemoryUserRepository;
import com.alexizquierdo.courtbook.user.application.usecase.GetUserService;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeactivateCourtServiceTest {

    private static final PasswordHash HASH = new PasswordHash("hashed:existing-user");
    private static final Money PRICE = Money.euros(new BigDecimal("18.00"));

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryCourtRepository courts = new InMemoryCourtRepository();
    private final DeactivateCourtService service = new DeactivateCourtService(new GetUserService(users), courts);

    private final UserId admin = users.save(User.createAdmin("Root", "Admin", Email.of("root@x.com"), HASH)).getId();
    private final UserId player = users.save(User.create("Ana", "López", Email.of("ana@x.com"), HASH)).getId();
    private final CourtId court = courts.save(Court.create(ClubId.generate(), "Pista 1", Sport.PADEL,
            Duration.ofMinutes(90), new CourtPricing(PRICE, PRICE))).getId();

    private Court deactivate(UserId requester, CourtId courtId) {
        return service.deactivateCourt(new DeactivateCourtCommand(requester, courtId));
    }

    private boolean isStoredAsActive() {
        return courts.findById(court).orElseThrow().isActive();
    }

    @Test
    void anAdminDeactivatesACourtAndRepeatingItChangesNothing() {
        assertThat(deactivate(admin, court).isActive()).isFalse();
        assertThat(deactivate(admin, court).isActive()).isFalse();
        assertThat(isStoredAsActive()).isFalse();
    }

    @Test
    void anUnknownCourtIsNotFound() {
        assertThatThrownBy(() -> deactivate(admin, CourtId.generate())).isInstanceOf(CourtNotFoundException.class);
    }

    @Test
    void aPlayerCannotDeactivateCourts() {
        assertThatThrownBy(() -> deactivate(player, court)).isInstanceOf(AdminRequiredException.class);
        assertThat(isStoredAsActive()).isTrue();
    }
}
