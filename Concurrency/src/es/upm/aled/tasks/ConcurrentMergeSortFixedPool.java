package es.upm.aled.tasks;

import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ConcurrentMergeSortFixedPool implements Callable<int[]> {

	private static ExecutorService executor;
	private static int numThreads = 0; 
	private static int cores; 
	private int[] list;

	public ConcurrentMergeSortFixedPool(int[] list) {
		this.list = list;
	}

	@Override
	public int[] call() { // dentro del call se ejecuta el método recursivo que hemos definido 
		numThreads++;
		//System.out.println("Created thread number " + numThreads);
		return this.mergeSort(list);
	}
	
	public int[] mergeSort(int[] list) {
		// Caso base
		if (list.length == 1) {
			return list;
		}

		// Paso recursivo
		int[] left = Arrays.copyOfRange(list, 0, list.length / 2);
		int[] right = Arrays.copyOfRange(list, list.length / 2, list.length);
		int[] sortedMerged = null;
		// Sin threads
		if (numThreads >= cores) {
			int[] sortedLeft = mergeSort(left);
			int[] sortedRight = mergeSort(right);
			sortedMerged = new int[list.length];
			int iMerged = 0, iLeft = 0, iRight = 0;
			while (iLeft < sortedLeft.length || iRight < sortedRight.length) {
				if (iLeft == sortedLeft.length) {
					sortedMerged[iMerged] = sortedRight[iRight];
					iMerged++;
					iRight++;
				} else if (iRight == sortedRight.length) {
					sortedMerged[iMerged] = sortedLeft[iLeft];
					iMerged++;
					iLeft++;
				} else if (sortedLeft[iLeft] <= sortedRight[iRight]) {
					sortedMerged[iMerged] = sortedLeft[iLeft];
					iMerged++;
					iLeft++;
				} else if (sortedLeft[iLeft] > sortedRight[iRight]) {
					sortedMerged[iMerged] = sortedRight[iRight];
					iMerged++;
					iRight++;
				}
			}
			
		}
		// Con threads
		else {
			// Crea dos threads, uno para izquierda y otro para derecha
			Callable<int[]> taskLeft = new ConcurrentMergeSortFixedPool(left);
			Callable<int[]> taskRight = new ConcurrentMergeSortFixedPool(right);
			// Arranca ambos threads
			Future<int[]> futureSortedLeft = executor.submit(taskLeft);
			Future<int[]> futureSortedRight = executor.submit(taskRight);

			try {
				// Espera a que los threads terminen
				int[] sortedLeft = futureSortedLeft.get();
				int[] sortedRight = futureSortedRight.get();

				sortedMerged = new int[list.length];
				int iMerged = 0, iLeft = 0, iRight = 0;
				while (iLeft < sortedLeft.length || iRight < sortedRight.length) {
					if (iLeft == sortedLeft.length) {
						sortedMerged[iMerged++] = sortedRight[iRight++];
					} else if (iRight == sortedRight.length) {
						sortedMerged[iMerged++] = sortedLeft[iLeft++];
					} else if (sortedLeft[iLeft] <= sortedRight[iRight]) {
						sortedMerged[iMerged++] = sortedLeft[iLeft++];
					} else {
						sortedMerged[iMerged++] = sortedRight[iRight++];
					}
				}
			} catch (Exception e) {
				System.out.println("Task was interrupted or threw an exception: " + e.getMessage());
			}
		}
		// Return
		return sortedMerged;
	}

	public static void main(String[] args) {
		int[] listBazillion = new int[10000000];
		for (int i = 0; i < listBazillion.length; i++) {
			listBazillion[i] = 10000000 - i;
		}

		long t1 = System.nanoTime();

		// Crea un ThreadPool con tantos threads como cores
		cores = Runtime.getRuntime().availableProcessors();
		System.out.println("Using " + cores + " cores.");
		executor = Executors.newFixedThreadPool(cores);

		Callable<int[]> task = new ConcurrentMergeSortFixedPool(listBazillion);
		// El método submit() lanza la tarea y espera al resultado
		Future<int[]> futureSortedList = executor.submit(task);
		try {
			int[] sortedList = futureSortedList.get();
			long t2 = System.nanoTime();
			System.out.println("Tiempo: " + (t2 - t1) + " ns");
		} catch (Exception e) {
			System.out.println("Task was interrupted: " + e.getMessage());
		} finally {
			// Cierra el ThreadPool
			executor.shutdown();
		}
	}
}