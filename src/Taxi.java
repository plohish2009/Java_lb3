import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class Taxi implements Runnable {
    private static int counter = 0;
    private final int id;
    private int cordx;
    private int cordy;
    private final int speed = 40;
    private AtomicBoolean isAvailable;
    private AtomicBoolean isRunning;
    private final ReentrantLock lock;
    private Dispatcher dispatcher;
    private BlockingQueue<Client> assignedOrders;
    
    public Taxi(int cordx, int cordy, Dispatcher dispatcher) {
        this.id = ++counter;
        this.cordx = cordx;
        this.cordy = cordy;
        this.isAvailable = new AtomicBoolean(true);
        this.isRunning = new AtomicBoolean(true);
        this.lock = new ReentrantLock();
        this.dispatcher = dispatcher;
        this.assignedOrders = new LinkedBlockingQueue<>();
        System.out.printf("[%s] Taxi #%d created at (%d, %d)\n", 
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), 
                id, cordx, cordy);
    }
    
    public void run() {
        System.out.printf("[%s] Taxi #%d started working\n", 
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id);
        while (isRunning.get()) {
            try {
                Client client = assignedOrders.take();
                processOrder(client);
            } catch (InterruptedException e) {
                if (!isRunning.get()) {
                    System.out.printf("[%s] Taxi #%d received stop signal, shutting down...\n", 
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id);
                    break;
                }
                Thread.currentThread().interrupt();
            }
        }
        System.out.printf("[%s] Taxi #%d stopped working\n", 
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id);
    }
    
    public void acceptOrder(Client client) {
        try {
            assignedOrders.put(client);
        } catch (InterruptedException e) {
            System.out.printf("[%s] Taxi #%d interrupted while accepting order\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id);
            Thread.currentThread().interrupt();
        }
    }
    
    private void processOrder(Client client) {
        lock.lock();
        try {
            if (!isRunning.get()) {
                return;
            }
            
            isAvailable.set(false);
            
            System.out.printf("[%s] Taxi #%d accepted order: %s\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id, client);
            
            double distanceToClient = calculateDistance(cordx, cordy, client.getCordx(), client.getCordy());
            int timeToClient = (int) Math.round(distanceToClient / speed * 1000);
            
            System.out.printf("[%s] Taxi #%d driving to client. Distance: %.2f, Time: %dms\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), 
                    id, distanceToClient, timeToClient);
            
            sleepWithInterruptCheck(timeToClient);
            if (!isRunning.get()) {
                System.out.printf("Taxi #%d interrupted during trip to client\n", id);
                return;
            }
            
            cordx = client.getCordx();
            cordy = client.getCordy();
            System.out.printf("[%s] Taxi #%d picked up client at (%d, %d)\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id, cordx, cordy);
            
            double distanceToDest = calculateDistance(cordx, cordy, client.getDestx(), client.getDesty());
            int timeToDest = (int) Math.round(distanceToDest / speed * 1000);
            
            System.out.printf("[%s] Taxi #%d driving to destination. Distance: %.2f, Time: %dms\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), 
                    id, distanceToDest, timeToDest);
            
            sleepWithInterruptCheck(timeToDest);
            if (!isRunning.get()) {
                System.out.printf("Taxi #%d interrupted during trip to destination\n", id);
                return;
            }
            
            cordx = client.getDestx();
            cordy = client.getDesty();
            
            System.out.printf("[%s] Taxi #%d completed order. Now at (%d, %d)\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id, cordx, cordy);
            
        } catch (InterruptedException e) {
            System.out.printf("[%s] Taxi #%d was interrupted during order processing\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id);
            Thread.currentThread().interrupt();
        } finally {
            isAvailable.set(true);
            lock.unlock();
            dispatcher.notifyTaxiAvailable(this);
        }
    }
    
    private void sleepWithInterruptCheck(long millis) throws InterruptedException {
        long endTime = System.currentTimeMillis() + millis;
        while (System.currentTimeMillis() < endTime) {
            if (!isRunning.get()) {
                throw new InterruptedException("Taxi stopping");
            }
            long remaining = Math.min(100, endTime - System.currentTimeMillis());
            if (remaining > 0) {
                Thread.sleep(remaining);
            }
        }
    }
    
    public void stop() {
        isRunning.set(false);
        // Добавляем пустой клиент, чтобы разблокировать take() если такси ожидает
        try {
            assignedOrders.put(new Client(0, 0, 0, 0));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.printf("[%s] Taxi #%d stop requested\n", 
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), id);
    }
    
    public boolean isAvailable() {
        return isAvailable.get();
    }
    
    public boolean isRunning() {
        return isRunning.get();
    }
    
    public int getId() {
        return id;
    }
    
    public int getCordx() {
        return cordx;
    }
    
    public int getCordy() {
        return cordy;
    }
    
    public double getDistanceTo(int x, int y) {
        return calculateDistance(cordx, cordy, x, y);
    }
    
    private double calculateDistance(int x1, int y1, int x2, int y2) {
        return Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(y2 - y1, 2));
    }
}