package academy;

/** Supplied fixture builders for SM tests. Each returns the new row's id. Call LabData.reset() first. */
final class Fixtures {
    private final LabData lab;
    Fixtures(LabData lab) { this.lab = lab; }

    /** A PENDING transfer, inserted directly so workflow tests do not depend on your submit code. */
    long pendingTransfer(String company, long employeeId, long sourceTeamId, long targetTeamId) {
        return lab.in(company, () -> {
            lab.db.update("insert into transfers(employee_id,source_team_id,target_team_id,reason) values(?,?,?,?)",
                    employeeId, sourceTeamId, targetTeamId, "Fixture transfer");
            return lab.db.queryForObject("select max(id) from transfers", Long.class);
        });
    }

    String status(String company, long transferId) {
        return lab.in(company, () -> lab.db.queryForObject("select status from transfers where id=?", String.class, transferId));
    }

    /** The team the employee belonged to on that day (yyyy-mm-dd), or null. Exclusive end dates. */
    Long teamOn(String company, long employeeId, String day) {
        return lab.in(company, () -> lab.db.queryForList("select team_id from assignments where employee_id=?"
                + " and starts_on<=? and (ends_on is null or ends_on>?)", Long.class, employeeId, day, day)
                .stream().findFirst().orElse(null));
    }

    int openAssignments(String company, long employeeId) {
        return lab.count(company, "select count(*) from assignments where employee_id=? and ends_on is null", employeeId);
    }

    int assignments(String company) {
        return lab.count(company, "select count(*) from assignments");
    }
}
