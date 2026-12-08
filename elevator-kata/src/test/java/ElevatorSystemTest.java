import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** The spec. Make the tests pass from top to bottom. */
@Timeout(value = 5, unit = TimeUnit.SECONDS)
class ElevatorSystemTest {

    private static List<Integer> run(ElevatorSystem system, int steps) {
        List<Integer> floors = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            system.step();
            floors.add(system.currentFloor(0));
        }
        return floors;
    }

    @Test
    void startsAtGroundAndStaysIdle() {
        var system = new ElevatorSystem(1, 10);
        assertEquals(0, system.currentFloor(0));
        assertEquals(List.of(0, 0), run(system, 2));
    }

    @Test
    void movesOneFloorPerStepAndStopsAtTarget() {
        var system = new ElevatorSystem(1, 10);
        system.select(0, 3);
        assertEquals(List.of(1, 2, 3, 3), run(system, 4));
    }

    @Test
    void finishesCurrentDirectionBeforeReversing() {
        var system = new ElevatorSystem(1, 10);
        system.select(0, 5);
        run(system, 2);                 // now at floor 2, going up
        system.select(0, 1);            // behind
        system.select(0, 7);            // ahead
        assertEquals(List.of(3, 4, 5, 6, 7, 6, 5, 4, 3, 2, 1, 1), run(system, 12));
    }

    @Test
    void hallCallBringsAnElevator() {
        var system = new ElevatorSystem(2, 10);
        system.call(5, ElevatorSystem.Direction.UP);
        for (int i = 0; i < 5; i++) system.step();
        assertTrue(system.currentFloor(0) == 5 || system.currentFloor(1) == 5);
    }

    @Test
    void duplicateRequestChangesNothing() {
        var system = new ElevatorSystem(1, 10);
        system.select(0, 2);
        system.select(0, 2);
        assertEquals(List.of(1, 2, 2), run(system, 3));
    }

    @Test
    void rejectsFloorOutsideBuilding() {
        var system = new ElevatorSystem(1, 10);
        assertThrows(IllegalArgumentException.class, () -> system.select(0, 10));
        assertThrows(IllegalArgumentException.class,
                () -> system.call(-1, ElevatorSystem.Direction.UP));
    }

    // Part 2: concurrency
    @Test
    void doesNotLoseRequestsFromManyThreads() throws InterruptedException {
        int floors = 200;
        var system = new ElevatorSystem(1, floors);
        var start = new CountDownLatch(1);
        Set<Integer> visited = new HashSet<>();
        var failures = new ArrayList<Throwable>();
        List<Thread> threads = new ArrayList<>();

        for (int t = 0; t < 8; t++) {
            int offset = t;
            threads.add(new Thread(() -> {
                try {
                    start.await();
                    for (int f = offset; f < floors; f += 8) system.select(0, f);
                } catch (Throwable e) {
                    synchronized (failures) { failures.add(e); }
                }
            }));
        }
        threads.forEach(Thread::start);
        start.countDown();

        // step concurrently with the writers
        visited.add(system.currentFloor(0));
        while (threads.stream().anyMatch(Thread::isAlive)) {
            system.step();
            visited.add(system.currentFloor(0));
        }
        for (Thread thread : threads) thread.join();
        // anything still pending is reached within two full sweeps
        visited.addAll(run(system, 2 * floors));

        assertEquals(List.of(), failures);
        assertEquals(floors, visited.size());
    }
}
