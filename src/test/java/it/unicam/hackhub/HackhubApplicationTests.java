package it.unicam.hackhub;

import it.unicam.hackhub.bootstrap.DataSeeder;
import it.unicam.hackhub.controller.HackathonController;
import it.unicam.hackhub.model.enums.StaffRole;
import it.unicam.hackhub.repository.HackathonRepository;
import it.unicam.hackhub.repository.StaffMemberRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class HackhubApplicationTests extends HackhubApplicationIT {
    @Autowired DataSeeder seed;
    @Autowired HackathonRepository events;
    @Autowired StaffMemberRepository staff;
    @Autowired HackathonController controller;

    @Test
    @Transactional
    void demosAreUsableAndNotRecreatedAfterDeletion() {
        var first = events.findByName("HackHub Demo 1").orElseThrow();
        var second = events.findByName("HackHub Demo 2").orElseThrow();
        var now = LocalDateTime.now();
        assertTrue(first.canRegister() && first.getRegistrationDeadline().isAfter(now));
        assertTrue(second.canSubmit() && second.getStartDate().isBefore(now) && second.getEndDate().isAfter(now));
        assertEquals(first.getEndDate(), first.getSubmissionDeadline());
        assertEquals(second.getEndDate(), second.getSubmissionDeadline());
        controller.deleteHackathon(staff.findByUsername("organizer1").orElseThrow().getStaffId(), first.getHackathonId());
        seed.seed();
        assertTrue(events.findByName("HackHub Demo 1").isEmpty());
    }

    @Test
    void cliFiltersStaffByRequestedRole() {
        long organizer = staff.findByUsername("organizer1").orElseThrow().getStaffId();
        var judges = controller.listSelectableStaffByRole(organizer, StaffRole.JUDGE);
        assertEquals(Set.of("judge1", "judge2"), judges.stream()
                .map(HackathonController.StaffSelectView::username).collect(Collectors.toSet()));
    }
}
