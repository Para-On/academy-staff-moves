package academy;

import java.util.*;
import java.time.*;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.*;

@Repository
class TrackStore {
    private final JdbcTemplate db;
    TrackStore(JdbcTemplate db) { this.db = db; }

    Map<String,Object> row(String sql, Object... params) {
        var rows=db.queryForList(sql,params);
        if (rows.isEmpty()) throw new Problem(404,"NOT_FOUND");
        return rows.get(0);
    }

    void check(boolean valid) { if(!valid) throw new Problem(400,"INVALID_INPUT"); }
    void blocked(String sql, Object... params) {
        if (!db.queryForList(sql,params).isEmpty()) throw new Problem(409,"DEPENDENT_RECORD");
    }

    @Transactional(propagation=Propagation.MANDATORY)
    void audit(Actor actor, String entity, long id, String action, int delta) {
        db.update("insert into events(actor_id,entity_type,entity_id,action,quantity_delta) values(?,?,?,?,?)",
                actor.id(),entity,id,action,delta);
    }

    @Transactional(propagation=Propagation.MANDATORY)
    Map<String,Object> lockOpen(long id) {
        var record=row("select * from transfers where id=? for update",id);
        if(!"PENDING".equals(record.get("status"))) throw new Problem(409,"ALREADY_DECIDED");
        return record;
    }


    static final LocalDate TODAY = LocalDate.of(2026,6,15);
    record Edit(String fullName,String email) {}
    record Change(String name,Boolean accepting) {}
    void allowRead(Actor actor,long id) {
        if(actor.role().equals("employee") && actor.id()!=id) throw new Problem(404,"NOT_FOUND");
    }
    void edit(long id,Edit e) {
        check(e.fullName()!=null && e.fullName().strip().length()>=2 && e.email()!=null && e.email().contains("@"));
        db.update("update employees set full_name=?,email=? where id=?",e.fullName().strip(),e.email().strip().toLowerCase(Locale.ROOT),id);
    }
    void checkDeactivation(long id) {
        blocked("select id from transfers where employee_id=? and status='PENDING'",id);
        blocked("select id from assignments where employee_id=? and starts_on>=? and ends_on is null",id,TODAY);
        db.update("update assignments set ends_on=? where employee_id=? and ends_on is null",TODAY,id);
    }
    void change(long id,Map<String,Object> old,Change e) {
        check(e.name()!=null && e.name().strip().length()>=2 && e.accepting()!=null);
        db.update("update teams set name=?,accepting=? where id=?",e.name().strip(),e.accepting(),id);
    }
    Map<String,Object> teamAt(long employee,LocalDate day) {
        return row("select team_id from assignments where employee_id=? and starts_on<=? and (ends_on is null or ends_on>?)",employee,day,day);
    }
    @Transactional(propagation=Propagation.MANDATORY)
    void writeDecision(long id, Actor actor) {
        actor.require("reviewer");
        var t=lockOpen(id);
        Object who=t.get("employee_id"), target=t.get("target_team_id");
        row("select id from employees where id=? and active=1 for update",who);
        if(db.queryForList("select id from teams where id=? and accepting=1 for update",target).isEmpty())
            throw new Problem(409,"INTAKE_CLOSED");
        int n=db.update("update assignments set ends_on=? where employee_id=? and team_id=? and ends_on is null and starts_on<?",
            TODAY,who,t.get("source_team_id"),TODAY);
        if(n!=1) throw new Problem(409,"STALE_SOURCE");
        db.update("insert into assignments(employee_id,team_id,starts_on,transfer_id) values(?,?,?,?)",who,target,TODAY,id);
        db.update("update transfers set status='APPROVED',decided_by=?,decided_at=utc_timestamp(6) where id=?",actor.id(),id);
        audit(actor,"transfers",id,"APPROVED",0);
    }
    void other(long id,Actor actor,String reason) {
        check(reason!=null && reason.strip().length()>=3 && reason.strip().length()<=200);
        lockOpen(id);
        db.update("update transfers set status='REJECTED',decided_by=?,decided_at=utc_timestamp(6),rejection_reason=? where id=?",actor.id(),reason.strip(),id);
    }
}
