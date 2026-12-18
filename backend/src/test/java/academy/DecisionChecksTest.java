package academy;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Prepared race, rollback and role checks for POST /api/transfers/{id}/approve.
 * They fail on the starter by design. Remove each @Disabled when its ticket says so, run them, and explain the result.
 */
@EnabledIfEnvironmentVariable(named = "LAB_MYSQL", matches = "1")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DecisionChecksTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    LabData lab;
    Fixtures fx;

    @BeforeEach void reset() { lab = new LabData(db); fx = new Fixtures(lab); lab.reset(); }
    @AfterEach void disarm() { Faults.disarm(); }

    @Disabled("T20: remove after your approve action works")
    @Test void twoReviewersApproveAtOnceAndClosedIntakeIsRefused() throws Exception {
        long lea = fx.pendingTransfer("acacia", 11, 101, 102);
        var first = new LabClient(port).as("acacia", 21);
        var second = new LabClient(port).as("acacia", 21);
        var replies = TwoClients.race(() -> first.post("/transfers/" + lea + "/approve", null),
                () -> second.post("/transfers/" + lea + "/approve", null));
        var codes = new TreeSet<Integer>();
        replies.forEach(r -> codes.add(r.status()));
        assertEquals(Set.of(200, 409), codes, replies.toString());
        assertTrue(replies.stream().anyMatch(r -> r.body().contains("ALREADY_DECIDED")), replies.toString());
        assertEquals("APPROVED", fx.status("acacia", lea));
        assertEquals(1, fx.openAssignments("acacia", 11));
        assertEquals(101L, fx.teamOn("acacia", 11, "2026-06-14"));
        assertEquals(102L, fx.teamOn("acacia", 11, "2026-06-15"));
        assertEquals(1, lab.count("acacia", "select count(*) from events where action='APPROVED'"));

        long nico = fx.pendingTransfer("acacia", 12, 101, 103);
        var refused = first.post("/transfers/" + nico + "/approve", null);
        assertEquals(409, refused.status(), refused.body());
        assertTrue(refused.body().contains("INTAKE_CLOSED"), refused.body());
        assertEquals("PENDING", fx.status("acacia", nico));
        assertEquals(101L, fx.teamOn("acacia", 12, "2026-06-15"));
        assertEquals(3, fx.assignments("acacia"));
        assertEquals(1, lab.count("acacia", "select count(*) from events"));
        assertEquals(102L, fx.teamOn("bamboo", 11, "2026-06-15"));
        assertEquals(0, lab.count("bamboo", "select count(*) from events"));
    }

    @Disabled("T20: remove after your approve action works")
    @Test void aFailureBeforeCommitChangesNothing() throws Exception {
        long id = fx.pendingTransfer("acacia", 11, 101, 102);
        Faults.arm("decision");
        var reply = new LabClient(port).as("acacia", 21).post("/transfers/" + id + "/approve", null);
        assertEquals(500, reply.status(), reply.body());
        assertEquals("PENDING", fx.status("acacia", id));
        assertEquals(2, fx.assignments("acacia"));
        assertEquals(101L, fx.teamOn("acacia", 11, "2026-06-15"));
        assertEquals(1, fx.openAssignments("acacia", 11));
        assertEquals(0, lab.count("acacia", "select count(*) from events"));
    }

    @Disabled("T23: remove after you add the server role check")
    @ParameterizedTest(name = "actor {0} cannot approve")
    @ValueSource(ints = {11, 12, 31, 41})
    void onlyTheReviewerApproves(int actor) throws Exception {
        long id = fx.pendingTransfer("acacia", 11, 101, 102);
        assertEquals(403, new LabClient(port).as("acacia", actor).post("/transfers/" + id + "/approve", null).status());
        assertEquals(401, new LabClient(port).post("/transfers/" + id + "/approve", null).status());
        assertEquals("PENDING", fx.status("acacia", id));
        assertEquals(2, fx.assignments("acacia"));
        assertEquals(101L, fx.teamOn("acacia", 11, "2026-06-15"));
        assertEquals(0, lab.count("acacia", "select count(*) from events"));
    }
}
