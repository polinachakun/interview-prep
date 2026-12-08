# Elevator control system

Control `N` elevators in a building with floors `0..floors-1`.

## API

- `call(floor, direction)`: someone on a floor presses up or down.
- `select(elevatorId, floor)`: someone inside an elevator presses a floor button.
- `step()`: each elevator moves at most one floor.
- `currentFloor(elevatorId)`: where the elevator is now.

## Rules

- All elevators start idle at floor 0.
- An elevator keeps its direction while there are requests ahead, then reverses.
- Stopping takes no extra step. Capacity is unlimited.
- A repeated request changes nothing. A floor outside the building throws `IllegalArgumentException`.
- `call` and `select` can come from many threads while `step` runs.

## Order of implementation

`currentFloor` → `select` → `step` → `call`

## Run

```bash
mvn -q test
```
