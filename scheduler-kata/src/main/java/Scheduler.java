import java.time.Duration;
import java.util.*;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Job scheduler, 60 минут.
 * Нельзя: ScheduledExecutorService, Timer, DelayQueue.
 */

//КОНСТРУКТОР   запускает поток-воркер, тот сразу видит пустую очередь и засыпает
//
//SCHEDULE      взял замок → положил Job в очередь → позвонил → отдал замок
//
//ВОРКЕР        (в цикле)
//взял замок
//пусто?        → сплю
//ещё рано?     → сплю оставшееся время
//пора          → забрал задачу
//отдал замок
//выполнил
public class Scheduler {

    private static class Job {
        final String id;
        final Runnable task;
        final long runAt;

        Job(String id, Runnable task, long runAt) {
            this.id = id;
            this.task = task;
            this.runAt = runAt;
        }
    }

    private final PriorityQueue<Job> queue =
            new PriorityQueue<>((a, b) -> Long.compare(a.runAt, b.runAt));
    private final Map<String, Job> pending = new HashMap<>();

    private final ReentrantLock lock = new ReentrantLock();//замок schedule и воркер не трогают очередь одновременно
    private final Condition changed = lock.newCondition();//воркер спит, а schedule его будит
    private final List<Thread> threads = new ArrayList<>();
    private boolean stopped = false;

    public Scheduler(int workers) {
        for (int i = 0; i < workers; i++) {
            Thread worker = new Thread(() -> runWorker());
            threads.add(worker);
            worker.start();
        }
    }

    private void runWorker() {
        while (true) {// внешний: задача за задачей
            Job job;
            lock.lock();
            try {
                while (true) {  // внутренний: ждём своего часа
                    if (stopped) return;

                    if (queue.isEmpty()) {                                // 1. задач нет
                        changed.await();                                  //    сплю до звонка
                    } else {
                        long wait=queue.peek().runAt - System.nanoTime();// 2. сколько ещё ждать

                        if(wait<=0){
                            break;// 3. пора!
                        }

                        changed.awaitNanos(wait);// 4. рано, дремлю
                    }
                }
                job = queue.poll();
                pending.remove(job.id);
            } catch (InterruptedException e) {
                return;                   // поток просят остановиться// заснуть на звоночке
            } finally {
                lock.unlock();
            }
            // выполняем БЕЗ замка, чтобы не блокировать остальных
            try {
                job.task.run();
            } catch (RuntimeException e) {
                System.err.println("Job failed: " + e);
            }
        }
    }

    /**
     * Runs the task once, no earlier than after the delay. Returns a job id.
     */
    public String schedule(Runnable task, Duration delay) {
        long ranAt = System.nanoTime() + delay.toNanos();
        String id = UUID.randomUUID().toString();
        lock.lock();
        try {
            if (stopped) throw new IllegalStateException("Scheduler is shut down");
            Job job = new Job(id, task, ranAt);
            queue.add(job);
            pending.put(id, job);
            changed.signalAll();
        } finally {
            lock.unlock();
        }
        return id;
    }

    /**
     * Returns true if the job was cancelled before it started running.
     */
    public boolean cancel(String jobId) {
        lock.lock();
        try {
            Job job = pending.remove(jobId);
            if (job == null) return false;   // нет такой, уже запущена или отменена
            queue.remove(job);
            changed.signalAll();
            return true;
        }finally {
            lock.unlock();
        }
    }

    /**
     * Stops accepting new jobs and releases all threads.
     */
    public void shutdown() throws InterruptedException {
        lock.lock();
        try {
            stopped=true;
            changed.signalAll();
        } finally {
            lock.unlock();
        }
        for(Thread worker:threads){
            worker.join(5000);
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Scheduler scheduler = new Scheduler(4);
        long start = System.nanoTime();

        for (int delay : new int[]{300, 100, 200}) {
            scheduler.schedule(
                    () -> System.out.println("job " + delay + " ran at "
                            + (System.nanoTime() - start) / 1_000_000 + " ms"),
                    Duration.ofMillis(delay));
        }

        Thread.sleep(500);
        scheduler.shutdown();
    }
}
