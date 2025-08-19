package models;

import java.time.LocalDateTime;

public class Timesheet {
    public Long timesheetId;
    public Long workerId;
    public Long agencyId;
    public LocalDateTime createdDate;

    public Timesheet(Long timesheetId, Long agencyId, LocalDateTime createdDate) {
        this.timesheetId = timesheetId;
        this.agencyId = agencyId;
        this.createdDate = createdDate;
    }


    public Timesheet() {}

    @Override
    public String toString() {
        return "Timesheet{" +
                "timesheetId=" + timesheetId +
                ", workerId=" + workerId +
                ", agencyId=" + agencyId +
                ", createdDate=" + createdDate +
                '}';
    }

}
