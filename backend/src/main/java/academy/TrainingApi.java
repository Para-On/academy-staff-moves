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
        // T10: implement the scoped filters and paging in the directory repository.
        throw Problem.exercise("T10");
    }

    @PostMapping("/employees")
    Object create(@SessionAttribute Actor actor, @RequestBody Map<String,Object> body) {
        actor.require("admin");
        throw Problem.exercise("T09");
    }

    @GetMapping("/employees/{id}")
    Object detail(@SessionAttribute Actor actor, @PathVariable long id) {
        store.allowRead(actor,id);
        return store.row("select * from employees where id=?",id);
    }

    @PutMapping("/employees/{id}")
    @Transactional
    Object edit(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody TrackStore.Edit input) {
        actor.require("admin");
        store.row("select id from employees where id=? for update",id);
        store.edit(id,input);
        store.audit(actor,"employees",id,"EDIT",0);
        return detail(actor,id);
    }

    @DeleteMapping("/employees/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    void deactivate(@SessionAttribute Actor actor, @PathVariable long id) {
        actor.require("admin");
        var old=store.row("select active from employees where id=? for update",id);
        if ("0".equals(old.get("active").toString()) || Boolean.FALSE.equals(old.get("active"))) return;
        store.checkDeactivation(id);
        db.update("update employees set active=false where id=?",id);
        store.audit(actor,"employees",id,"DEACTIVATE",0);
    }

    @GetMapping("/teams")
    Object related(@SessionAttribute Actor actor) {
        if ("teams".equals("routes") && actor.role().equals("employee")) throw new Problem(403,"FORBIDDEN");
        var items=db.queryForList("select * from teams order by id");
        return Map.of("items",items,"total",items.size(),"page",0,"size",Math.max(20,items.size()));
    }

    @PostMapping("/teams")
    Object addRelated(@SessionAttribute Actor actor, @RequestBody Map<String,Object> body) {
        actor.require("admin");
        throw Problem.exercise("T16");
    }

    @PutMapping("/teams/{id}")
    @Transactional
    Object updateRelated(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody TrackStore.Change input) {
        actor.require("admin");
        var current=store.row("select * from teams where id=? for update",id);
        store.change(id,current,input);
        store.audit(actor,"teams",id,"EDIT",0);
        return store.row("select * from teams where id=?",id);
    }

    @PostMapping("/transfers")
    Object submit(@SessionAttribute Actor actor, @RequestBody Map<String,Object> body) {
        actor.require("employee");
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
        // T20: obtain store.lockOpen(id), validate eligibility and invoke the writer.
        throw Problem.exercise("T20");
    }

    record NoteInput(String reason) {}
    @PostMapping("/transfers/{id}/reject")
    @Transactional
    Object other(@SessionAttribute Actor actor, @PathVariable long id, @RequestBody NoteInput input) {
        actor.require("reviewer");
        store.other(id, actor, input.reason());
        store.audit(actor,"transfers",id,"REJECTED",0);
        return store.row("select * from transfers where id=?",id);
    }

    @GetMapping("/events")
    Object events(@SessionAttribute Actor actor) {
        if (!Set.of("admin","auditor").contains(actor.role())) throw new Problem(403,"FORBIDDEN");
        return db.queryForList("select * from events order by occurred_at desc,id desc limit 100");
    }
}
