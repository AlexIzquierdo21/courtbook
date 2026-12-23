package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.port.in.CreateCourtCommand;
import com.alexizquierdo.courtbook.club.application.usecase.CreateCourtService;
import com.alexizquierdo.courtbook.club.domain.exception.ClubNotFoundException;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.model.Court;
import com.alexizquierdo.courtbook.club.domain.model.Sport;
import com.alexizquierdo.courtbook.club.domain.valueobject.ClubId;
import com.alexizquierdo.courtbook.club.domain.valueobject.CourtPricing;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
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
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateCourtServiceTest {

    private static final PasswordHash HASH = new PasswordHash("hashed:existing-user");
    private static final Money OFF_PEAK = Money.euros(new BigDecimal("18.00"));
    private static final Money PEAK = Money.euros(new BigDecimal("28.00"));

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryClubRepository clubs = new InMemoryClubRepository();
    private final InMemoryCourtRepository courts = new InMemoryCourtRepository();
    private final CreateCourtService service = new CreateCourtService(new GetUserService(users), clubs, courts);

    private final UserId admin = users.save(User.createAdmin("Root", "Admin", Email.of("root@x.com"), HASH)).getId();
    private final UserId player = users.save(User.create("Ana", "López", Email.of("ana@x.com"), HASH)).getId();
    private final ClubId club = clubs.save(Club.create("Norte", "C/ Mayor 1",
            new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0)), List.of())).getId();

    private Court create(UserId requester, ClubId clubId) {
        return service.createCourt(new CreateCourtCommand(
                requester, clubId, "Pista 1", Sport.PADEL, Duration.ofMinutes(90), OFF_PEAK, PEAK));
    }

    @Test
    void anAdminCreatesAnActiveCourtWithEveryField() {
        Court court = create(admin, club);

        assertThat(court.getClubId()).isEqualTo(club);
        assertThat(court.getName()).isEqualTo("Pista 1");
        assertThat(court.getSport()).isEqualTo(Sport.PADEL);
        assertThat(court.getSlotDuration()).isEqualTo(Duration.ofMinutes(90));
        assertThat(court.getPricing()).isEqualTo(new CourtPricing(OFF_PEAK, PEAK));
        assertThat(court.isActive()).isTrue();
        assertThat(courts.findById(court.getId())).contains(court);
    }

    @Test
    void anUnknownClubIsNotFound() {
        assertThatThrownBy(() -> create(admin, ClubId.generate())).isInstanceOf(ClubNotFoundException.class);
    }

    // The role is checked first: a PLAYER gets ADMIN_REQUIRED even if the club does not exist.
    @Test
    void aPlayerCannotCreateCourts() {
        assertThatThrownBy(() -> create(player, club)).isInstanceOf(AdminRequiredException.class);
        assertThatThrownBy(() -> create(player, ClubId.generate())).isInstanceOf(AdminRequiredException.class);
        assertThat(courts.findByClub(club)).isEmpty();
    }
}
