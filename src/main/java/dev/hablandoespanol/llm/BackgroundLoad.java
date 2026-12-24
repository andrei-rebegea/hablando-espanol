package dev.hablandoespanol.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicBoolean;

/** Loads a model while the learner is still typing. One load at a time; a failure is only logged. */
public final class BackgroundLoad {

    private static final Logger log = LoggerFactory.getLogger(BackgroundLoad.class);
    private final AtomicBoolean loading = new AtomicBoolean();
    private final Runnable load;

    public BackgroundLoad(Runnable load) {
        this.load = load;
    }

    public void start() {
        if (loading.compareAndSet(false, true)) {
            Thread.ofVirtual().name("load-model").start(() -> {
                try {
                    load.run();
                } catch (RuntimeException e) {
                    log.info("The model could not be loaded in advance: {}", e.toString());
                } finally {
                    loading.set(false);
                }
            });
        }
    }
}
