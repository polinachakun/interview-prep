# Time-based key-value store

[LeetCode 981](https://leetcode.com/problems/time-based-key-value-store/), made thread-safe.

## API

- `set(key, value, timestamp)`: store the value of a key at the given time.
- `get(key, timestamp)`: return the value with the largest time not after `timestamp`.
- If the key is missing or all entries are later, return `""`.
- Timestamps of one key are strictly increasing.

```text
set("foo", "bar", 1)
get("foo", 3)  -> "bar"
set("foo", "bar2", 4)
get("foo", 5)  -> "bar2"
get("foo", 0)  -> ""
```

## Run

```bash
mvn -q compile
java -cp target/classes TimeMap
```
