import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class App {
    public static void main(String[] args) throws Exception {
        System.out.println("Starting Taxi Management System...");
        
        // Создаем диспетчера
        Dispatcher dispatcher = new Dispatcher();
        
        // Создаем и регистрируем такси
        System.out.println("Creating taxis...");
        Taxi[] taxis = new Taxi[5];
        for (int i = 0; i < taxis.length; i++) {
            taxis[i] = new Taxi(0, 0, dispatcher);
            dispatcher.addTaxi(taxis[i]);
        }
        
        // Запускаем такси в отдельных потоках
        ExecutorService taxiExecutor = Executors.newFixedThreadPool(taxis.length);
        for (Taxi taxi : taxis) {
            taxiExecutor.execute(taxi);
        }
        
        // Запускаем поток диспетчера для распределения заказов
        ExecutorService dispatcherExecutor = Executors.newSingleThreadExecutor();
        dispatcherExecutor.execute(dispatcher);
        
        // Запускаем генератор клиентов
        ClientGenerator generator = new ClientGenerator(dispatcher);
        generator.startGenerating(0, 2, TimeUnit.SECONDS);

        System.out.println("System running for 30 seconds...");
        Thread.sleep(30000);
        
        
        //Останавливаем генератор клиентов
        generator.stopGenerating();
        
        //Останавливаем диспетчер
        dispatcher.stop();
        
        //Останавливаем поток диспетчера
        dispatcherExecutor.shutdown();
        
        //Останавливаем каждое такси
        for (Taxi taxi : taxis) {
            taxi.stop();
        }
        taxiExecutor.shutdown();
        
        //Ждем завершения текущих поездок (но не более 10 секунд)
        System.out.println("Waiting for taxis to complete current rides...");
        if (!taxiExecutor.awaitTermination(10, TimeUnit.SECONDS)) {
            System.out.println("Forcing shutdown...");
            taxiExecutor.shutdownNow();
            Thread.sleep(1000);
        }
        
        // Ждем завершения диспетчера
        if (!dispatcherExecutor.awaitTermination(5, TimeUnit.SECONDS)) {
            dispatcherExecutor.shutdownNow();
        }
    
        System.out.println("\nTaxi Management System shutdown complete");
    }
}