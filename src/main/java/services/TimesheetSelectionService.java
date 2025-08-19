package services;

import models.Timesheet;

import java.util.Map;
import java.util.HashMap;
import java.util.Queue;
import java.util.LinkedList;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;


public class TimesheetSelectionService {
    private static final int BATCH_SIZE = 150;

    public List<Timesheet> selectTimesheets(List<Timesheet> allTimesheets) {
        Map<Long, Queue<Timesheet>> agencyMap = new HashMap<>();

        // group by agency and order by datetime
        for (Timesheet t : allTimesheets) {
            // in this case is better use LinkedList because i'm working with queues.
            agencyMap.computeIfAbsent(t.agencyId, k -> new LinkedList<>()).add(t);
        }

        for (Queue<Timesheet> queue : agencyMap.values()) {
            List<Timesheet> sorted = new ArrayList<>(queue);
            sorted.sort(Comparator.comparing(ts -> ts.createdDate));
            queue.clear();
            queue.addAll(sorted);
        }

        List<Timesheet> batch = new ArrayList<>();
        List<Long> agencyIds = new ArrayList<>(agencyMap.keySet());

        while (batch.size() < BATCH_SIZE && !agencyMap.isEmpty()) {
            Iterator<Long> iter = agencyIds.iterator();
            while (iter.hasNext() && batch.size() < BATCH_SIZE) {
                Long agencyId = iter.next();
                Queue<Timesheet> queue = agencyMap.get(agencyId);
                if (!queue.isEmpty()) {
                    batch.add(queue.poll()); // add the next element to the batch
                }
                if (queue.isEmpty()) {
                    iter.remove(); // delete the agency because it no longer has any timesheets.
                }
            }
        }

        return batch;
    }
}
