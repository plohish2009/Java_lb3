import java.util.concurrent.BlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.ConcurrentHashMap;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

public class Dispatcher implements Runnable {
    private BlockingQueue<Client> orderQueue;
    private ConcurrentHashMap<Integer, Taxi> allTaxis;
    private List<Taxi> availableTaxis;
    private final ReentrantLock taxiSelectionLock;
    private AtomicBoolean isRunning;
    
    public Dispatcher() {
        this.orderQueue = new PriorityBlockingQueue<>(10, (c1, c2) -> 
            Long.compare(c1.getTimestamp(), c2.getTimestamp()));
        this.allTaxis = new ConcurrentHashMap<>();
        this.availableTaxis = new ArrayList<>();
        this.taxiSelectionLock = new ReentrantLock();
        this.isRunning = new AtomicBoolean(true);
    }
    
    public void run() {
        System.out.printf("Dispatcher started\n");
        
        while (isRunning.get()) {
            try {
                Client client = orderQueue.take();
                Taxi nearestTaxi = findNearestTaxi(client.getCordx(), client.getCordy());                
                if (nearestTaxi != null) {
                    assignOrderToTaxi(nearestTaxi, client);
                } else {
                    // Если нет свободных такси, возвращаем заказ в очередь
                    System.out.printf("[%s] No available taxis for order: %s. Returning to queue.\n",
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")), client);
                    orderQueue.put(client);
                    // Короткая пауза перед следующей попыткой
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                if (!isRunning.get()) {
                    break;
                }
                Thread.currentThread().interrupt();
            }
        }
        
        System.out.printf("Dispatcher stopped\n");
    }
    
    private void assignOrderToTaxi(Taxi taxi, Client client) {
        System.out.printf("[%s] Dispatcher assigned order to Taxi #%d: %s\n",
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")),
                taxi.getId(), client);
        // Помечаем такси как занятое
        removeFromAvailable(taxi);


        // Добавляем заказ в очередь такси (или устанавливаем текущий клиент)
        taxi.acceptOrder(client);
    }
    
    public void addTaxi(Taxi taxi) {
        allTaxis.put(taxi.getId(), taxi);
        if (taxi.isAvailable()) {
            taxiSelectionLock.lock();
            try {
                availableTaxis.add(taxi);
            } finally {
                taxiSelectionLock.unlock();
            }
        }
    }
    
    public void submitOrder(Client client) {
        try {
            System.out.printf("[%s] New order submitted: %s. Queue size: %d\n", 
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")),
                    client, orderQueue.size());
            orderQueue.put(client);
        } catch (Exception e) {
            System.out.println("Error submitting order: " + e.getMessage());
        }
    }
    
    public Client assignTaxi(Taxi taxi) throws InterruptedException {
        return null;
    }
    
    public void notifyTaxiAvailable(Taxi taxi) {
        if (taxi.isAvailable()) {
            taxiSelectionLock.lock();
            try {
                if (!availableTaxis.contains(taxi)) {
                    availableTaxis.add(taxi);
                    System.out.printf("[%s] Taxi #%d is now available\n",
                        LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")),
                        taxi.getId());
                }
            } finally {
                taxiSelectionLock.unlock();
            }
        }
    }
    
    private void removeFromAvailable(Taxi taxi) {
        taxiSelectionLock.lock();
        try {
            availableTaxis.remove(taxi);
        } finally {
            taxiSelectionLock.unlock();
        }
    }
    
    public Taxi findNearestTaxi(int x, int y) {
        taxiSelectionLock.lock();
        try {
            if (availableTaxis.isEmpty()) {
                return null;
            }
            
            Taxi nearest = null;
            double minDistance = Double.MAX_VALUE;
            
            for (Taxi taxi : availableTaxis) {
                if (taxi.isAvailable()) {
                    double distance = taxi.getDistanceTo(x, y);
                    if (distance < minDistance) {
                        minDistance = distance;
                        nearest = taxi;
                    }
                }
            }
            
            return nearest;
        } finally {
            taxiSelectionLock.unlock();
        }
    }
    
    public int getQueueSize() {
        return orderQueue.size();
    }
    
    public int getAvailableTaxisCount() {
        taxiSelectionLock.lock();
        try {
            return availableTaxis.size();
        } finally {
            taxiSelectionLock.unlock();
        }
    }
    
    public void stop() {
        isRunning.set(false);
        orderQueue.clear();
        System.out.printf("[%s] Dispatcher stop requested\n", 
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss.SSS")));
    }
}