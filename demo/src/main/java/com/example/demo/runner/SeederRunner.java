package com.example.demo.runner;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Component;

import com.example.demo.model.PrescriptionType;
import com.example.demo.service.PrescriptionService;
import com.example.demo.task.DataSeederTask;

@Component
public class SeederRunner implements CommandLineRunner {

	private static final Logger log = LoggerFactory.getLogger(SeederRunner.class);

	private final TaskExecutor taskExecutor;
	private final PrescriptionService prescriptionService;

	public SeederRunner(@Qualifier("seedExecutor") TaskExecutor taskExecutor, PrescriptionService prescriptionService) {
		this.taskExecutor = taskExecutor;
		this.prescriptionService = prescriptionService;
	}

	@Override
	public void run(String... args) throws Exception {
// We'll adapt Spring's TaskExecutor to a java.util.concurrent.ExecutorService to get Futures
		if (!(taskExecutor instanceof ExecutorService)) {
// create a fixed executor to match the TaskExecutor config
			log.info("Wrapping TaskExecutor with a new fixed thread pool of 4 threads for futures");
		}

		ExecutorService executor = Executors.newFixedThreadPool(4, r -> new Thread(r, "seed-exec-thread"));

		try {
			int perThread = 30;

			List<Callable<Integer>> callables = new ArrayList<>();

// create 4 tasks: alternate type FOOD and MEDICINE for variety
			for (int t = 0; t < 4; t++) {
				PrescriptionType type = (t % 2 == 0) ? PrescriptionType.FOOD : PrescriptionType.MEDICINE;
				int startIndex = t * perThread + 1;
				DataSeederTask task = new DataSeederTask(prescriptionService, "seed-task-" + t, type, perThread,
						startIndex);
				callables.add(task);
			}

			List<Future<Integer>> futures = executor.invokeAll(callables);

// collect results
			int totalInserted = 0;
			for (Future<Integer> f : futures) {
				try {
					Integer inserted = f.get();
					totalInserted += (inserted != null) ? inserted : 0;
				} catch (ExecutionException ee) {
					log.error("Task execution failed", ee.getCause());
				}
			}

			log.info("Seeding completed. Total inserted = {}", totalInserted);
		} finally {
// graceful shutdown
			executor.shutdown();
			if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
				executor.shutdownNow();
			}
		}
	}
}