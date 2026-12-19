package braintraining.ui;

import braintraining.data.CloudException;

import javax.swing.SwingWorker;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/**
 * İnternete bağlanan işleri arka planda çalıştırır.
 *
 * Swing'de ekranı çizen tek bir iş parçacığı (Event Dispatch Thread) vardır; ağ isteği
 * orada yapılırsa pencere donar. Bu yüzden iş {@link SwingWorker} ile ayrı bir iş
 * parçacığında yapılır, sonucu ise yine ekran iş parçacığında ekrana yansıtılır.
 */
final class Background {

    /** Arka planda çalışacak, hata verebilecek iş. */
    @FunctionalInterface
    interface Task<T> {
        T run() throws CloudException;
    }

    private Background() {
    }

    /**
     * @param task      arka planda çalışan iş
     * @param onSuccess iş bitince ekran iş parçacığında çalışır
     * @param onError   hata olursa ekran iş parçacığında, Türkçe mesajla çalışır
     */
    static <T> void run(Task<T> task, Consumer<T> onSuccess, Consumer<String> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.run();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException e) {
                    Throwable cause = e.getCause();
                    onError.accept(cause instanceof CloudException
                            ? cause.getMessage()
                            : "Beklenmeyen bir hata oluştu.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
