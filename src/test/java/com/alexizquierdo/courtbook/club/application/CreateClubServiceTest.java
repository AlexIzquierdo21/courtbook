package com.alexizquierdo.courtbook.club.application;

import com.alexizquierdo.courtbook.club.application.port.in.CreateClubCommand;
import com.alexizquierdo.courtbook.club.application.usecase.CreateClubService;
import com.alexizquierdo.courtbook.club.domain.model.Club;
import com.alexizquierdo.courtbook.club.domain.valueobject.OpeningHours;
import com.alexizquierdo.courtbook.club.domain.valueobject.PeakWindow;
import com.alexizquierdo.courtbook.user.application.InMemoryUserRepository;
import com.alexizquierdo.courtbook.user.application.usecase.GetUserService;
import com.alexizquierdo.courtbook.user.domain.exception.AdminRequiredException;
import com.alexizquierdo.courtbook.user.domain.exception.UserNotFoundException;
import com.alexizquierdo.courtbook.user.domain.model.User;
import com.alexizquierdo.courtbook.user.domain.valueobject.Email;
import com.alexizquierdo.courtbook.user.domain.valueobject.PasswordHash;
import com.alexizquierdo.courtbook.user.domain.valueobject.UserId;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CreateClubServiceTest {

    private static final PasswordHash HASH = new PasswordHash("hashed:existing-user");
    private static final OpeningHours HOURS = new OpeningHours(LocalTime.of(8, 0), LocalTime.of(23, 0));
    private static final List<PeakWindow> WINDOWS = List.of(
            new PeakWindow(Set.of(DayOfWeek.MONDAY), LocalTime.of(18, 0), LocalTime.of(22, 0)));

    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryClubRepository clubs = new InMemoryClubRepository();
    private final CreateClubService service = new CreateClubService(new GetUserService(users), clubs);

    private Club create(UserId requester) {
        return service.createClub(new CreateClubCommand(requester, "Pádel Norte", "C/ Mayor 1", HOURS, WINDOWS));
    }

    @Test
    void anAdminCreatesAClubWithEveryField() {
        User admin = users.save(User.createAdmin("Root", "Admin", Email.of("root@x.com"), HASH));

        Club club = create(admin.getId());

        assertThat(club.getName()).isEqualTo("Pádel Norte");
        assertThat(club.getAddress()).isEqualTo("C/ Mayor 1");
        assertThat(club.getOpeningHours()).isEqualTo(HOURS);
        assertThat(club.getPeakWindows()).isEqualTo(WINDOWS);
        assertThat(clubs.findById(club.getId())).contains(club);
    }

    @Test
    void aPlayerCannotCreateClubs() {
        User player = users.save(User.create("Ana", "López", Email.of("ana@x.com"), HASH));

        assertThatThrownBy(() -> create(player.getId())).isInstanceOf(AdminRequiredException.class);
        assertThat(clubs.findAll()).isEmpty();
    }

    @Test
    void anUnknownRequesterIsNotFound() {
        assertThatThrownBy(() -> create(UserId.generate())).isInstanceOf(UserNotFoundException.class);
        assertThat(clubs.findAll()).isEmpty();
    }
}
