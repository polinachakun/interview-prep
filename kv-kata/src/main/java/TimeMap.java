import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

class TimeMap {

    class Entry{
        int timestamp;
        String value;

        Entry(int timestamp, String value) {
            this.timestamp = timestamp;
            this.value = value;
        }

    }

    private Map<String, List<Entry>> map;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public TimeMap() {
        map=new HashMap<>();
    }

    public  void set(String key, String value, int timestamp) {
        lock.writeLock().lock();
        try {
            map.putIfAbsent(key, new ArrayList<>());
            //  Добавляем запись в список данного ключа
            map.get(key).add(new Entry(timestamp,value));
        } finally {
            lock.writeLock().unlock();
        }

    }

    public synchronized String get(String key, int timestamp) {
        lock.readLock().lock();
        try {
            if(!map.containsKey(key)){
                return "";
            }

            List<Entry> entries = map.get(key);

            int left=0;
            int right=entries.size()-1;
            int answer=-1;

            while (left <= right) {
                int mid=left+(right-left)/2;
                if(entries.get(mid).timestamp<=timestamp){
                    answer=mid;
                    left=mid+1;
                }else{
                    right=mid-1;
                }
            }

            if(answer==-1){
                return "";
            }

            return entries.get(answer).value;
        } finally {
            lock.readLock().unlock();
        }
    }


    public static void main(String[] args) {
        TimeMap map = new TimeMap();
        map.set("foo", "bar", 1);
        System.out.println(map.get("foo", 1)); // bar
        System.out.println(map.get("foo", 3)); // bar
        map.set("foo", "bar2", 4);
        System.out.println(map.get("foo", 4)); // bar2
        System.out.println(map.get("foo", 5)); // bar2
        System.out.println("[" + map.get("foo", 0) + "]"); // []
    }
}
