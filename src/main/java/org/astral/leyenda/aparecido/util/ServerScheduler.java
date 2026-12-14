package org.astral.leyenda.aparecido.util;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import org.astral.leyenda.aparecido.Aparecido;

import org.jetbrains.annotations.NotNull;

import java.util.Comparator;
import java.util.PriorityQueue;

/** Tareas diferidas en el hilo del servidor. */
public final class ServerScheduler {

	/** Cola ordenada por vencimiento. */
	private static final PriorityQueue<Task> TASKS = new PriorityQueue<>(
			Comparator.comparingLong(Task::due).thenComparingLong(Task::seq));

	private record Task(long due, long seq, @NotNull Runnable action) {
	}

	private static long now;
	private static long seq;

	private ServerScheduler() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> tick());
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> TASKS.clear());
	}

	/** Ejecuta action dentro de delayTicks ticks. */
	public static void schedule(int delayTicks, @NotNull Runnable action) {
		TASKS.add(new Task(now + Math.max(1, delayTicks), seq++, action));
	}

	private static void tick() {
		now++;
		Task task;
		while ((task = TASKS.peek()) != null && task.due() <= now) {
			TASKS.poll();
			try {
				task.action().run();
			} catch (RuntimeException error) {
				Aparecido.LOGGER.error("Fallo una tarea programada", error);
			}
		}
	}
}
