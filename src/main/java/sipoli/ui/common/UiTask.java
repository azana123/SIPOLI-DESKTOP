package sipoli.ui.common;

import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Jalankan query di background; update UI di EDT lewat done(). */
public class UiTask<T> extends SwingWorker<T, Void> {
    private final Callable<T> work;
    private final Consumer<T> onSuccess;
    private final Consumer<Exception> onError;

    public UiTask(Callable<T> work, Consumer<T> onSuccess, Consumer<Exception> onError) {
        this.work = work;
        this.onSuccess = onSuccess;
        this.onError = onError;
    }

    @Override
    protected T doInBackground() throws Exception {
        return work.call();
    }

    @Override
    protected void done() {
        try {
            onSuccess.accept(get());
        } catch (ExecutionException e) {
            Throwable cause = e.getCause();
            onError.accept(cause instanceof Exception ex ? ex : new RuntimeException(cause));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            onError.accept(e);
        }
    }
}
