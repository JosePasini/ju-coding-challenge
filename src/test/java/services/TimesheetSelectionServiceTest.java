package services;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import models.Timesheet;

import java.io.InputStream;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.stream.Collectors;

import java.time.LocalDateTime;

public class TimesheetSelectionServiceTest {

    private static final int BATCH_SIZE = 150;
    private static final int AGENCIES_COUNT = 30;
    private static final int TIMESHEETS_PER_AGENCY = 6;

    @Test
    public void itAssertsTrue() {
        assertTrue(true);
    }

    @Test
    void testFairDistributionFromJson() throws Exception {

        // Leer el JSON desde resources
        InputStream is = getClass().getClassLoader().getResourceAsStream("timesheets.json");
        assertNotNull(is, "timesheets.json not found");

        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());

        List<Timesheet> allTimesheets = mapper.readValue(is, new TypeReference<List<Timesheet>>() {});

        TimesheetSelectionService service = new TimesheetSelectionService();
        List<Timesheet> batch = service.selectTimesheets(allTimesheets);

        // Batch bust be 150 or less
        assertTrue(batch.size() <= BATCH_SIZE);

        // Group by agency to validate presence and order
        Map<Long, List<Timesheet>> timesheetsByAgency = batch.stream()
                .collect(Collectors.groupingBy(ts -> ts.agencyId));

        for (Long agencyId : timesheetsByAgency.keySet()) {
            List<Timesheet> agencySheets = timesheetsByAgency.get(agencyId);

            // Validate that the agency has at least one timesheet
            assertTrue(!agencySheets.isEmpty(), "Agency " + agencyId + " does not have timesheets in the batch");

            // Validate order by createdDate
            for (int i = 1; i < agencySheets.size(); i++) {
                assertTrue(
                        !agencySheets.get(i).createdDate.isBefore(agencySheets.get(i - 1).createdDate),
                        "Timesheets agency id " + agencyId + " does not sorted by date"
                );
            }
        }
    }

    @Test
    void testNoisyNeighbourScenario() {
        List<Timesheet> timesheets = new ArrayList<>();

        // Agency A: 10000 timesheets
        for (int i = 0; i < 10000; i++) {
            timesheets.add(new Timesheet(1L, 1L, LocalDateTime.now().minusDays(i)));
        }

        // Agency B: just 1 timesheet
        timesheets.add(new Timesheet(2L, 2L, LocalDateTime.now()));

        TimesheetSelectionService service = new TimesheetSelectionService();
        List<Timesheet> batch = service.selectTimesheets(timesheets);

        // agency B must be represented
        boolean agencyBIncluded = batch.stream().anyMatch(ts -> ts.agencyId == 2L);
        assertTrue(agencyBIncluded, "Agency B must be represented in the batch");
    }

    @Test
    void testEqualDistributionMultipleAgencies() {
        List<Timesheet> timesheets = new ArrayList<>();

        LocalDateTime now = LocalDateTime.now();

        for (long agencyId = 1; agencyId <= AGENCIES_COUNT; agencyId++) {
            for (int i = 0; i < TIMESHEETS_PER_AGENCY; i++) {
                timesheets.add(new Timesheet(agencyId * 100 + i, agencyId, now.minusDays(i)));
            }
        }

        TimesheetSelectionService service = new TimesheetSelectionService();
        List<Timesheet> batch = service.selectTimesheets(timesheets);

        // Batch must be 150 elements
        assertTrue(batch.size() == BATCH_SIZE, "Batch must be exactly 150 timesheets");

        // Group by agency
        Map<Long, List<Timesheet>> grouped = batch.stream()
                .collect(Collectors.groupingBy(ts -> ts.agencyId));

        // Each agency must have an equal or nearly equal number of timesheets.
        // In this case: 150 / 30 = 5 timesheets per agency (as timesheetsPerAgency=6, there are more available)
        for (List<Timesheet> agencyTimesheets : grouped.values()) {
            assertTrue(agencyTimesheets.size() >= 4 && agencyTimesheets.size() <= 6,
                    "Each agency musy be between 4 an 6 timesheets, but it has " + agencyTimesheets.size());
        }


        Map<Long, Long> counts = batch.stream()
                .collect(Collectors.groupingBy(ts -> ts.agencyId, Collectors.counting()));

        for (Map.Entry<Long, Long> entry : counts.entrySet()) {
            Long agencyId = entry.getKey();
            Long count = entry.getValue();
            System.out.println("Agency " + agencyId + " has " + count + " timesheets");

            assertTrue(count == 5, "Agency " + agencyId + " should have exactly 5 timesheets, it has " + count);
        }

    }

}
