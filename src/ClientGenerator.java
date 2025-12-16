import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ClientGenerator {
    private Dispatcher dispatcher;
    private ScheduledExecutorService scheduler;
    private Random random;
    private AtomicBoolean isRunning;
    
    public ClientGenerator(Dispatcher dispatcher) {
        this.dispatcher = dispatcher;
        this.scheduler = Executors.newScheduledThreadPool(1);
        this.random = new Random();
        this.isRunning = new AtomicBoolean(false);
    }
    
    public void startGenerating(int initialDelay, int period, TimeUnit unit) {
        if (!isRunning.getAndSet(true)) {
            scheduler.scheduleAtFixedRate(this::generateClient, initialDelay, period, unit);
            System.out.println("Client generator started");
        }
    }
    
    public void stopGenerating() {
        if (isRunning.getAndSet(false)) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(1, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
            }
            System.out.println("Client generator stopped");
        }
    }
    
    private void generateClient() {
        if (!isRunning.get()) {
            return;
        }
        
        int min = -100;
        int max = 100;
        
        int startX = random.nextInt(max - min + 1) + min;
        int startY = random.nextInt(max - min + 1) + min;
        int destX = random.nextInt(max - min + 1) + min;
        int destY = random.nextInt(max - min + 1) + min;
        
        Client client = new Client(startX, startY, destX, destY);
        dispatcher.submitOrder(client);
    }
}