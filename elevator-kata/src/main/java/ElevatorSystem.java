import java.util.TreeSet;

public class ElevatorSystem {

    public enum Direction { UP, DOWN }
    private final Elevator[] cars;
    private final int floors;

    public ElevatorSystem(int elevators, int floors) {
        this.floors = floors;
        cars = new Elevator[elevators];
        for (int i = 0; i < elevators; i++) {
            cars[i] = new Elevator();
        }
    }

    private static class Elevator {
        int currentFloor = 0;//where am I
        Direction direction=null;
        final TreeSet<Integer> stops = new TreeSet<>();
    }

    /** A person on a floor presses the up or down button. */
    public synchronized void call(int floor, Direction direction) {
        checkFloor(floor);
        int best = 0;//ищем ближайший лифт
        for (int i = 1; i < cars.length; i++) {
            if (Math.abs(cars[i].currentFloor - floor) < Math.abs(cars[best].currentFloor - floor)) {
                best = i;
            }
        }
        select(best, floor);
    }

    private boolean hasAbove(Elevator car) {
        return car.stops.higher(car.currentFloor) != null;
    }

    private boolean hasBelow(Elevator car) {
        return car.stops.lower(car.currentFloor) != null;
    }


//1. ОСМОТРЕТЬСЯ   есть ли кнопки выше? ниже?
 //           2. РЕШИТЬ        куда ехать
//3. ЕХАТЬ         на один этаж
//4. ПОГАСИТЬ      кнопку этажа, где оказался
    private void move(Elevator car) {
        // 1. осмотреться
        boolean above = hasAbove(car);
        boolean below = hasBelow(car);

// 2. решить
        boolean keepGoing = (car.direction == Direction.UP && above)
                || (car.direction == Direction.DOWN && below);

        if (!keepGoing) {                 // если НЕ продолжаю — выбираю заново
            if (above)      car.direction = Direction.UP;
            else if (below) car.direction = Direction.DOWN;
            else            car.direction = null;
        }

        // 3. ехать
        if (car.direction == Direction.UP)   car.currentFloor++;
        if (car.direction == Direction.DOWN) car.currentFloor--;

        car.stops.remove(car.currentFloor);
    }
    /** A person inside an elevator presses a floor button. */
    public synchronized void select(int elevatorId, int floor) {
        checkFloor(floor);
        cars[elevatorId].stops.add(floor);
    }

    /** Each elevator moves at most one floor. */
    public synchronized void step() {
        for (Elevator car : cars) {
            move(car);
        }// для каждого лифта — подвинуть его  → move(car)
    }

    public synchronized int currentFloor(int elevatorId) {
        return cars[elevatorId].currentFloor;
    }


    private void checkFloor(int floor) {
        if (floor < 0 || floor >= floors) {
            throw new IllegalArgumentException("floor " + floor + " is out of range");
        }
    }
}
