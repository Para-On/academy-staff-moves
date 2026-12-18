package academy;

import java.util.*;
import java.time.*;
import java.util.regex.Pattern;
import org.springframework.stereotype.Repository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.*;

/** Supplied helpers for the SM workflow. Learner rules stay in your own service code. */
@Repository
class TrackStore {
    private final JdbcTemplate db;
    TrackStore(JdbcTemplate db) { this.db = db; }
    static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    Map<String,Object> row(String sql, Object... params) {
        var rows=db.queryForList(sql,params);
        if (rows.isEmpty()) throw new Problem(404,"NOT_FOUND");
        return rows.get(0);
    }

    void check(boolean valid) { if(!valid) throw new Problem(400,"INVALID_INPUT"); }
    void blocked(String sql, Object... params) {
        if (!db.queryForList(sql,params).isEmpty()) throw new Problem(409,"DEPENDENT_RECORD");
    }
    static String name(String value, String field) {
        String v = value == null ? "" : value.strip();
        if (v.length() < 2 || v.length() > 100) throw Problem.field(field, "2 to 100 characters");
        return v;
    }

    @Transactional(propagation=Propagation.MANDATORY)
    void audit(Actor actor, String entity, long id, String action, int delta) {
        db.update("insert into events(actor_id,entity_type,entity_id,action,quantity_delta) values(?,?,?,?,?)",
                actor.id(),entity,id,action,delta);
    }

    /** Locks one transfer row and refuses anything that is no longer PENDING. Call it first in a decision. */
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
        String fullName = name(e.fullName(), "fullName");
        String email = e.email() == null ? "" : e.email().strip().toLowerCase(Locale.ROOT);
        if (email.length() > 160 || !EMAIL.matcher(email).matches()) throw Problem.field("email", "valid email");
        db.update("update employees set full_name=?,email=? where id=?",fullName,email,id);
    }
    void checkDeactivation(long id) {
        blocked("select id from transfers where employee_id=? and status='PENDING'",id);
        blocked("select id from assignments where employee_id=? and starts_on>=? and ends_on is null",id,TODAY);
        db.update("update assignments set ends_on=? where employee_id=? and ends_on is null",TODAY,id);
    }
    void change(long id,Map<String,Object> old,Change e) {
        String name = name(e.name(), "name");
        if (e.accepting() == null) throw Problem.field("accepting", "true or false");
        db.update("update teams set name=?,accepting=? where id=?",name,e.accepting(),id);
    }
    /** Supplied as-of query • the team_id row of the assignment open on that day; 404 if there is none. */
    Map<String,Object> teamAt(long employee,LocalDate day) {
        return row("select team_id from assignments where employee_id=? and starts_on<=? and (ends_on is null or ends_on>?)",employee,day,day);
    }

    /** Locks the employee row and returns it (id, code, active). 404 if it does not exist. It decides nothing. */
    @Transactional(propagation=Propagation.MANDATORY)
    Map<String,Object> lockEmployee(long employeeId) {
        return row("select id,code,active from employees where id=? for update",employeeId);
    }

    /** Locks the employee's open assignment and returns it (id, team_id, starts_on), or null when none is open. */
    @Transactional(propagation=Propagation.MANDATORY)
    Map<String,Object> lockOpenAssignment(long employeeId) {
        var rows=db.queryForList("select id,team_id,starts_on from assignments where employee_id=? and ends_on is null for update",employeeId);
        return rows.isEmpty() ? null : rows.get(0);
    }

    /** Locks the team row and returns it (id, code, name, accepting). 404 if it does not exist. It decides nothing. */
    @Transactional(propagation=Propagation.MANDATORY)
    Map<String,Object> lockTeam(long teamId) {
        return row("select id,code,name,accepting from teams where id=? for update",teamId);
    }

    /**
     * Supplied close-and-open history writer • Closes the source assignment at TODAY, opens the target assignment
     * from TODAY, marks the transfer APPROVED and records one event. It checks nothing about eligibility: pass the
     * row returned by lockOpen, after your role, employee, source and intake checks, inside the same transaction.
     * It only refuses with 409 STALE_SOURCE when the close did not update exactly one row.
     */
    @Transactional(propagation=Propagation.MANDATORY)
    void writeDecision(Map<String,Object> lockedTransfer, Actor actor) {
        long id=((Number)lockedTransfer.get("id")).longValue();
        Object who=lockedTransfer.get("employee_id"), target=lockedTransfer.get("target_team_id");
        int n=db.update("update assignments set ends_on=? where employee_id=? and team_id=? and ends_on is null and starts_on<?",
            TODAY,who,lockedTransfer.get("source_team_id"),TODAY);
        if(n!=1) throw new Problem(409,"STALE_SOURCE");
        db.update("insert into assignments(employee_id,team_id,starts_on,transfer_id) values(?,?,?,?)",who,target,TODAY,id);
        db.update("update transfers set status='APPROVED',decided_by=?,decided_at=utc_timestamp(6) where id=?",actor.id(),id);
        Faults.check("decision");
        audit(actor,"transfers",id,"APPROVED",0);
    }

    /** Supplied decline action. */
    void other(long id,Actor actor,String reason) {
        String r = reason == null ? "" : reason.strip();
        if (r.length() < 3 || r.length() > 200) throw Problem.field("reason", "3 to 200 characters");
        lockOpen(id);
        db.update("update transfers set status='REJECTED',decided_by=?,decided_at=utc_timestamp(6),rejection_reason=? where id=?",actor.id(),r,id);
    }
}
