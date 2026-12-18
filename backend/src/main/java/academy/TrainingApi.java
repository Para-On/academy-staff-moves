package academy;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api")
class TrainingApi {
    private final JdbcTemplate db;
    private final TrackStore store;
    TrainingApi(JdbcTemplate db, TrackStore store) { this.db = db; this.store = store; }

    @GetMapping("/employees")
    Object list(@SessionAttribute Actor actor, @RequestParam(defaultValue="") String q) {
        // T10: implement the scoped filters with the supplied Paging.page helper.
        throw Problem.exercise("T10");
    }

    /** Supplied request DTO for T09. Validation and normalization are yours. */
    record EmployeeInput(String code, String fullName, String email, Long teamId) {}

    @PostMapping("/employees")
    @Allow("admin")
    Object create(@SessionAttribute Actor actor, @RequestBody EmployeeInput body) {
        throw Problem.exercise("T09");
    }

    @GetMapping("/employees/{id}")
    Object detail(@SessionAttribute Actor actor, @PathVariable long id) {
        store.allowRead(actor,id);
        return Rows.camel(store.row("select * from employees where id=?",id));
    }

    /** Supplied read for SM-05: the employee's team history, newest first. Employees see only their own. */
    @GetMapping("/employees/{id}/assignments")
    Object history(@SessionAttribute Actor actor, @PathVariable long id,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        store.allowRead(actor,id);
        store.row("select id from employees where id=?",id);
        return Paging.page(db, "a.id, a.employee_id, a.team_id, t.code team_code, t.name team_name, a.starts_on, a.ends_on, a.transfer_id",
                "from assignments a join teams t on t.id=a.team_id where a.employee_id=?", "a.starts_on desc, a.id desc",
                List.of(id), page, size);
    }

    @PutMapping("/employees/{id}")
    @Allow("admin")
    @Transactional
    Object edit(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody TrackStore.Edit input) {
        store.row("select id from employees where id=? for update",id);
        store.edit(id,input);
        store.audit(actor,"employees",id,"EDIT",0);
        return detail(actor,id);
    }

    @DeleteMapping("/employees/{id}")
    @Allow("admin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deactivate(@SessionAttribute Actor actor, @PathVariable long id) {
        var old=store.row("select active from employees where id=? for update",id);
        if ("0".equals(old.get("active").toString()) || Boolean.FALSE.equals(old.get("active"))) return;
        store.checkDeactivation(id);
        db.update("update employees set active=false where id=?",id);
        store.audit(actor,"employees",id,"DEACTIVATE",0);
    }

    @GetMapping("/teams")
    Object related(@SessionAttribute Actor actor, @RequestParam(defaultValue="") String q,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="20") int size) {
        String like = "%" + q.strip() + "%";
        return Paging.page(db, "*", "from teams where name like ? or code like ?", "code, id",
                List.of(like, like), page, size);
    }

    @GetMapping("/teams/{id}")
    Object relatedDetail(@SessionAttribute Actor actor, @PathVariable long id) {
        return Rows.camel(store.row("select * from teams where id=?",id));
    }

    @PostMapping("/teams")
    @Allow("admin")
    Object addRelated(@SessionAttribute Actor actor, @RequestBody Map<String,Object> body) {
        throw Problem.exercise("T16");
    }

    @PutMapping("/teams/{id}")
    @Allow("admin")
    @Transactional
    Object updateRelated(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody TrackStore.Change input) {
        var current=store.row("select * from teams where id=? for update",id);
        store.change(id,current,input);
        store.audit(actor,"teams",id,"EDIT",0);
        return relatedDetail(actor,id);
    }

    @PostMapping("/transfers")
    @Allow("employee")
    Object submit(@SessionAttribute Actor actor, @RequestBody Map<String,Object> body) {
        throw Problem.exercise("T19");
    }

    @GetMapping("/transfers")
    Object scoped(@SessionAttribute Actor actor) {
        // T24: fail closed until a role-scoped query is implemented.
        throw Problem.exercise("T24");
    }

    @PostMapping("/transfers/{id}/approve")
    @Transactional
    Object decide(@SessionAttribute Actor actor, @PathVariable long id) {
        // T23: add and test a server role check here before enabling the action.
        // T20: lock with store.lockOpen(id), store.lockEmployee(...), store.lockOpenAssignment(...) and
        //      store.lockTeam(...), recheck the rules (a failed check is a 409, e.g. INTAKE_CLOSED),
        //      then call store.writeDecision(lockedTransfer, actor).
        throw Problem.exercise("T20");
    }

    record NoteInput(String reason) {}
    @PostMapping("/transfers/{id}/reject")
    @Allow("reviewer")
    @Transactional
    Object other(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody NoteInput input) {
        store.other(id, actor, input.reason());
        store.audit(actor,"transfers",id,"REJECTED",0);
        return Rows.camel(store.row("select * from transfers where id=?",id));
    }

    @GetMapping("/events")
    @Allow({"admin","auditor"})
    Object events(@SessionAttribute Actor actor) {
        return Rows.camel(db.queryForList("select * from events order by occurred_at desc,id desc limit 100"));
    }
}
