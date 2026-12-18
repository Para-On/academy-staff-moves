package academy;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

/** Checks the supplied (not learner) routes against the contract. Runs in CI with LAB_MYSQL=1. */
@EnabledIfEnvironmentVariable(named = "LAB_MYSQL", matches = "1")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class SuppliedPathsTest {
    @LocalServerPort int port;
    @Autowired JdbcTemplate db;
    LabData lab;
    Fixtures fx;

    @BeforeEach void reset() { lab = new LabData(db); fx = new Fixtures(lab); lab.reset(); }

    @Test void supplyDeclineLeavesHistoryAndRejectsRepeat() throws Exception {
        long id = fx.pendingTransfer("acacia", 11, 101, 102);
        var reviewer = new LabClient(port).as("acacia", 21);
        var blank = reviewer.post("/transfers/" + id + "/reject", "{\"reason\":\" x \"}");
        assertEquals(400, blank.status());
        assertTrue(blank.body().contains("\"reason\""), blank.body());
        var ok = reviewer.post("/transfers/" + id + "/reject", "{\"reason\":\"No budget\"}");
        assertEquals(200, ok.status());
        assertTrue(ok.body().contains("\"status\":\"REJECTED\"") && ok.body().contains("\"rejectionReason\":\"No budget\""), ok.body());
        assertEquals(101L, fx.teamOn("acacia", 11, "2026-06-15"));
        assertEquals(2, fx.assignments("acacia"));
        assertEquals(409, reviewer.post("/transfers/" + id + "/reject", "{\"reason\":\"No budget\"}").status());
    }

    @Test void roleIsCheckedBeforeTheBody() throws Exception {
        long id = fx.pendingTransfer("acacia", 11, 101, 102);
        var employee = new LabClient(port).as("acacia", 11);
        assertEquals(403, employee.post("/transfers/" + id + "/reject", "{not json").status());
        assertEquals(403, employee.put("/teams/102", "{not json").status());
    }

    @Test void editsUseTheContractEnvelope() throws Exception {
        var admin = new LabClient(port).as("acacia", 31);
        var tooLong = admin.put("/employees/12", "{\"fullName\":\"" + "N".repeat(101) + "\",\"email\":\"nico@example.test\"}");
        assertEquals(400, tooLong.status());
        assertTrue(tooLong.body().contains("\"fullName\""), tooLong.body());
        assertEquals(400, admin.put("/employees/12", "{\"fullName\":\"Nico Uy\",\"email\":\"x@\"}").status());
        assertEquals(400, admin.put("/employees/12", "{\"fullName\":\"Nico Uy\",\"email\":\"nico@example.test\",\"teamId\":102}").status());
        var duplicate = admin.put("/employees/12", "{\"fullName\":\"Nico Uy\",\"email\":\" LEA@example.test \"}");
        assertEquals(409, duplicate.status());
        assertTrue(duplicate.body().contains("DUPLICATE_EMAIL"), duplicate.body());
        var renamed = admin.put("/employees/12", "{\"fullName\":\" Nico Uy \",\"email\":\"nico@example.test\"}");
        assertTrue(renamed.body().contains("\"fullName\":\"Nico Uy\""), renamed.body());

        var noIntake = admin.put("/teams/102", "{\"name\":\"Finance\"}");
        assertEquals(400, noIntake.status());
        assertTrue(noIntake.body().contains("\"accepting\""), noIntake.body());
        assertEquals(400, admin.put("/teams/102", "{\"code\":\"FIX\",\"name\":\"Finance\",\"accepting\":false}").status());
        var closed = admin.put("/teams/102", "{\"name\":\" Finance \",\"accepting\":false}");
        assertEquals(200, closed.status());
        assertTrue(closed.body().contains("\"name\":\"Finance\"") && closed.body().contains("\"accepting\":false"), closed.body());
        assertEquals(101L, fx.teamOn("acacia", 11, "2026-06-15"));
    }

    @Test void listsDetailsAndMissingRoutes() throws Exception {
        var employee = new LabClient(port).as("acacia", 11);
        var page = employee.get("/teams?size=1&page=1");
        assertEquals(200, page.status());
        assertTrue(page.body().contains("\"total\":3") && page.body().contains("\"size\":1"), page.body());
        assertEquals(400, employee.get("/teams?size=0").status());
        assertTrue(employee.get("/teams?q=leg").body().contains("\"code\":\"LEG\""));
        assertEquals(404, employee.get("/teams/199").status());
        assertEquals(200, new LabClient(port).as("bamboo", 11).get("/teams/199").status());
        assertTrue(employee.get("/employees/11").body().contains("\"fullName\":\"Lea Tan\""));
        assertEquals(404, employee.get("/employees/12").status());
        assertTrue(employee.get("/nope").body().contains("\"code\":\"NOT_FOUND\""));
    }
    @Test void historyIsNewestFirstAndScoped() throws Exception {
        lab.in("acacia", () -> lab.db.update("insert into assignments(employee_id,team_id,starts_on,ends_on) values(11,102,'2025-06-01','2026-01-01')"));
        var own = new LabClient(port).as("acacia", 11).get("/employees/11/assignments");
        assertEquals(200, own.status(), own.body());
        assertTrue(own.body().contains("\"total\":2"), own.body());
        assertTrue(own.body().indexOf("\"startsOn\":\"2026-01-01\"") < own.body().indexOf("\"startsOn\":\"2025-06-01\""), own.body());
        assertTrue(own.body().contains("\"teamCode\"") && own.body().contains("\"endsOn\":\"2026-01-01\""), own.body());
        assertEquals(404, new LabClient(port).as("acacia", 11).get("/employees/12/assignments").status());
        assertEquals(200, new LabClient(port).as("acacia", 41).get("/employees/12/assignments").status());
        assertEquals(404, new LabClient(port).as("acacia", 31).get("/employees/999/assignments").status());
    }
}
