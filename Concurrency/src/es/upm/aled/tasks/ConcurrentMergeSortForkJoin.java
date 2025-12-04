package es.upm.aled.tasks;

import java.util.Arrays;
import java.util.concurrent.RecursiveTask;
import java.util.concurrent.ForkJoinPool;

public class ConcurrentMergeSortForkJoin extends RecursiveTask<int[]> {

	private int[] list;

	public ConcurrentMergeSortForkJoin(int[] list) {
		this.list = list;
	}

	@Override
	protected int[] compute() {
		// Caso base
		if (list.length == 1) {
			return list;
		}

		// Paso recursivo
		int[] left = Arrays.copyOfRange(list, 0, list.length / 2);
		int[] right = Arrays.copyOfRange(list, list.length / 2, list.length);

		// Crea las subtareas
		ConcurrentMergeSortForkJoin taskLeft = new ConcurrentMergeSortForkJoin(left);
		ConcurrentMergeSortForkJoin taskRight = new ConcurrentMergeSortForkJoin(right);

		// Crea un nuevo thread para la mitad izquierda
		taskRight.fork();

		// Ejecuta en este mismo thread la mitad derecha
		int[] sortedLeft = taskLeft.compute();

		// Espera a que termine la mitad izquierda termine también
		int[] sortedRight = taskRight.join();

		
		int[] sortedMerged = new int[list.length];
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
		return sortedMerged;
	}

	public static void main(String[] args) {
		int[] listBazillion = new int[1000000];
		for (int i = 0; i < listBazillion.length; i++) {
			listBazillion[i] = 1000000 - i;
		}

		long t1 = System.nanoTime();
		
		// Crea un ForkJoinPool
		ForkJoinPool pool = new ForkJoinPool();
		
		ConcurrentMergeSortForkJoin task = new ConcurrentMergeSortForkJoin(listBazillion);
		
		// El método invoke() lanza la tarea y espera al resultado
		int[] sortedList = pool.invoke(task);

		long t2 = System.nanoTime();
		System.out.println("Tiempo: " + (t2 - t1) + " ns");

		// Cierra el ForkJoinPool
		pool.shutdown();
	}
}