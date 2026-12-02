package com.github.athanh.royAutoRestart.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * Folia scheduler adapter using reflection to support Folia's GlobalRegionScheduler,
 * EntityScheduler, and AsyncScheduler.
 */
public class FoliaSchedulerAdapter implements TaskScheduler {

    private final Plugin plugin;
    private final BukkitSchedulerAdapter fallbackAdapter;
    private final Set<Object> activeTasks = Collections.newSetFromMap(new ConcurrentHashMap<>());

    private Object globalRegionScheduler;
    private Method globalRun;
    private Method globalRunDelayed;
    private Method globalRunAtFixedRate;

    private Object asyncScheduler;
    private Method asyncRunNow;
    private Method asyncRunDelayed;

    private Method entityGetScheduler;
    private Method entityRun;

    private Method taskCancelMethod;

    public FoliaSchedulerAdapter(Plugin plugin) {
        this.plugin = plugin;
        this.fallbackAdapter = new BukkitSchedulerAdapter(plugin);
        initReflection();
    }

    private void initReflection() {
        try {
            Object server = Bukkit.getServer();
            Method getGlobalSched = server.getClass().getMethod("getGlobalRegionScheduler");
            globalRegionScheduler = getGlobalSched.invoke(server);

            Class<?> globalClass = globalRegionScheduler.getClass();
            globalRun = globalClass.getMethod("run", Plugin.class, Consumer.class);
            globalRunDelayed = globalClass.getMethod("runDelayed", Plugin.class, Consumer.class, long.class);
            globalRunAtFixedRate = globalClass.getMethod("runAtFixedRate", Plugin.class, Consumer.class, long.class, long.class);

            Method getAsyncSched = server.getClass().getMethod("getAsyncScheduler");
            asyncScheduler = getAsyncSched.invoke(server);

            Class<?> asyncClass = asyncScheduler.getClass();
            asyncRunNow = asyncClass.getMethod("runNow", Plugin.class, Consumer.class);
            asyncRunDelayed = asyncClass.getMethod("runDelayed", Plugin.class, Consumer.class, long.class, TimeUnit.class);

            entityGetScheduler = Entity.class.getMethod("getScheduler");
            Class<?> entitySchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.EntityScheduler");
            entityRun = entitySchedulerClass.getMethod("run", Plugin.class, Consumer.class, Runnable.class);

            Class<?> scheduledTaskClass = Class.forName("io.papermc.paper.threadedregions.scheduler.ScheduledTask");
            taskCancelMethod = scheduledTaskClass.getMethod("cancel");
        } catch (Throwable t) {
            plugin.getLogger().log(Level.WARNING, "[RoyAutoRestart] Failed to initialize Folia scheduler reflection, fallback to Bukkit", t);
        }
    }

    @Override
    public TaskWrapper runTask(Runnable runnable) {
        if (globalRegionScheduler != null && globalRun != null) {
            try {
                return trackOneShot(consumer -> globalRun.invoke(globalRegionScheduler, plugin, consumer), runnable);
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "[RoyAutoRestart] Error running Folia task", t);
            }
        }
        return fallbackAdapter.runTask(runnable);
    }

    @Override
    public TaskWrapper runTaskLater(Runnable runnable, long delayTicks) {
        if (globalRegionScheduler != null && globalRunDelayed != null) {
            try {
                long ticks = Math.max(1L, delayTicks);
                return trackOneShot(consumer -> globalRunDelayed.invoke(globalRegionScheduler, plugin, consumer, ticks), runnable);
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "[RoyAutoRestart] Error running Folia delayed task", t);
            }
        }
        return fallbackAdapter.runTaskLater(runnable, delayTicks);
    }

    @Override
    public TaskWrapper runTaskTimer(Runnable runnable, long delayTicks, long periodTicks) {
        if (globalRegionScheduler != null && globalRunAtFixedRate != null) {
            try {
                Consumer<Object> consumer = task -> runnable.run();
                Object scheduledTask = globalRunAtFixedRate.invoke(globalRegionScheduler, plugin, consumer, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
                if (scheduledTask != null) {
                    activeTasks.add(scheduledTask);
                    return () -> cancelTask(scheduledTask);
                }
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "[RoyAutoRestart] Error running Folia timer task", t);
            }
        }
        return fallbackAdapter.runTaskTimer(runnable, delayTicks, periodTicks);
    }

    @Override
    public TaskWrapper runTaskAsync(Runnable runnable) {
        if (asyncScheduler != null && asyncRunNow != null) {
            try {
                return trackOneShot(consumer -> asyncRunNow.invoke(asyncScheduler, plugin, consumer), runnable);
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "[RoyAutoRestart] Error running Folia async task", t);
            }
        }
        return fallbackAdapter.runTaskAsync(runnable);
    }

    @Override
    public TaskWrapper runTaskLaterAsync(Runnable runnable, long delayTicks) {
        if (asyncScheduler != null && asyncRunDelayed != null) {
            try {
                long delayMs = Math.max(1L, delayTicks) * 50L;
                return trackOneShot(consumer -> asyncRunDelayed.invoke(asyncScheduler, plugin, consumer, delayMs, TimeUnit.MILLISECONDS), runnable);
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "[RoyAutoRestart] Error running Folia delayed async task", t);
            }
        }
        return fallbackAdapter.runTaskLaterAsync(runnable, delayTicks);
    }

    @Override
    public TaskWrapper runAtEntity(Entity entity, Runnable runnable) {
        if (entity == null) {
            return () -> {};
        }
        if (entityGetScheduler != null && entityRun != null) {
            try {
                Object entityScheduler = entityGetScheduler.invoke(entity);
                if (entityScheduler != null) {
                    return trackOneShot(consumer -> entityRun.invoke(entityScheduler, plugin, consumer, null), runnable);
                }
            } catch (Throwable t) {
                plugin.getLogger().log(Level.SEVERE, "[RoyAutoRestart] Error running Folia entity task", t);
            }
        }
        return runTask(runnable);
    }

    @FunctionalInterface
    private interface ReflectiveTaskStarter {
        Object start(Consumer<Object> consumer) throws Throwable;
    }

    private TaskWrapper trackOneShot(ReflectiveTaskStarter starter, Runnable runnable) throws Throwable {
        AtomicBoolean finished = new AtomicBoolean(false);
        Consumer<Object> consumer = task -> {
            try {
                runnable.run();
            } finally {
                finished.set(true);
                activeTasks.remove(task);
            }
        };

        Object scheduledTask = starter.start(consumer);
        if (scheduledTask == null) {
            return () -> {};
        }

        if (!finished.get()) {
            activeTasks.add(scheduledTask);
            if (finished.get()) {
                activeTasks.remove(scheduledTask);
            }
        }
        return () -> cancelTask(scheduledTask);
    }

    private void cancelTask(Object scheduledTask) {
        if (scheduledTask != null && taskCancelMethod != null) {
            try {
                taskCancelMethod.invoke(scheduledTask);
            } catch (Throwable ignored) {}
        }
        activeTasks.remove(scheduledTask);
    }

    @Override
    public void cancelAll() {
        for (Object task : activeTasks) {
            if (taskCancelMethod != null) {
                try {
                    taskCancelMethod.invoke(task);
                } catch (Throwable ignored) {}
            }
        }
        activeTasks.clear();
        fallbackAdapter.cancelAll();
    }
}
