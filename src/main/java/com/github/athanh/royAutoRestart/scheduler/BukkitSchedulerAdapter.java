package com.github.athanh.royAutoRestart.scheduler;

import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

/**
 * Standard Bukkit scheduler adapter for Spigot, Paper, Purpur, Leaf.
 */
@RequiredArgsConstructor
public class BukkitSchedulerAdapter implements TaskScheduler {

    private final Plugin plugin;
    private final Set<BukkitTask> activeTasks = Collections.newSetFromMap(new ConcurrentHashMap<>());

    @Override
    public TaskWrapper runTask(Runnable runnable) {
        return trackOneShot(wrapped -> Bukkit.getScheduler().runTask(plugin, wrapped), runnable);
    }

    @Override
    public TaskWrapper runTaskLater(Runnable runnable, long delayTicks) {
        return trackOneShot(wrapped -> Bukkit.getScheduler().runTaskLater(plugin, wrapped, delayTicks), runnable);
    }

    @Override
    public TaskWrapper runTaskTimer(Runnable runnable, long delayTicks, long periodTicks) {
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, runnable, delayTicks, periodTicks);
        activeTasks.add(task);
        return () -> {
            task.cancel();
            activeTasks.remove(task);
        };
    }

    @Override
    public TaskWrapper runTaskAsync(Runnable runnable) {
        return trackOneShot(wrapped -> Bukkit.getScheduler().runTaskAsynchronously(plugin, wrapped), runnable);
    }

    @Override
    public TaskWrapper runTaskLaterAsync(Runnable runnable, long delayTicks) {
        return trackOneShot(wrapped -> Bukkit.getScheduler().runTaskLaterAsynchronously(plugin, wrapped, delayTicks), runnable);
    }

    @Override
    public TaskWrapper runAtEntity(Entity entity, Runnable runnable) {
        if (entity == null) {
            return () -> {};
        }
        return runTask(runnable);
    }

    private TaskWrapper trackOneShot(Function<Runnable, BukkitTask> starter, Runnable runnable) {
        AtomicBoolean finished = new AtomicBoolean(false);
        AtomicReference<BukkitTask> taskRef = new AtomicReference<>();

        BukkitTask task = starter.apply(() -> {
            try {
                runnable.run();
            } finally {
                finished.set(true);
                BukkitTask t = taskRef.get();
                if (t != null) {
                    activeTasks.remove(t);
                }
            }
        });

        taskRef.set(task);
        if (!finished.get()) {
            activeTasks.add(task);
            if (finished.get() || task.isCancelled()) {
                activeTasks.remove(task);
            }
        }

        return () -> {
            task.cancel();
            activeTasks.remove(task);
        };
    }

    @Override
    public void cancelAll() {
        for (BukkitTask task : activeTasks) {
            try {
                task.cancel();
            } catch (Throwable ignored) {}
        }
        activeTasks.clear();
    }
}
