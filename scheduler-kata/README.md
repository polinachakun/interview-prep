# Delayed job scheduler

Run tasks after a delay on a pool of worker threads, without `ScheduledExecutorService`, `Timer` or `DelayQueue`.

## API

- `schedule(task, delay)`: run the task once, not earlier than after the delay; returns a job id.
- `cancel(jobId)`: returns `true` if the job was cancelled before it started.
- `shutdown()`: stop the workers; running tasks finish, pending tasks are dropped.

## Run

```bash
mvn -q compile
java -cp target/classes Scheduler
```
