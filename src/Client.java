import java.util.Random;
public class Client {
    private int cordx;
    private int cordy;
    private int destx;
    private int desty;
    private long timestamp;
    
    public Client() {
        Random random = new Random();
        int min = -100;
        int max = 100;
        
        this.cordx = random.nextInt(max - min + 1) + min;
        this.cordy = random.nextInt(max - min + 1) + min;
        this.destx = random.nextInt(max - min + 1) + min;
        this.desty = random.nextInt(max - min + 1) + min;
        this.timestamp = System.currentTimeMillis();
    }
    
    public Client(int cordx, int cordy, int destx, int desty) {
        this.cordx = cordx;
        this.cordy = cordy;
        this.destx = destx;
        this.desty = desty;
        this.timestamp = System.currentTimeMillis();
    }
    
    public int getCordx() { return cordx; }
    public int getCordy() { return cordy; }
    public int getDestx() { return destx; }
    public int getDesty() { return desty; }
    public long getTimestamp() { return timestamp; }
    
    @Override
    public String toString() {
        return String.format("Client[From: (%d,%d) To: (%d,%d) Time: %d]", 
            cordx, cordy, destx, desty, timestamp);
    }
}
