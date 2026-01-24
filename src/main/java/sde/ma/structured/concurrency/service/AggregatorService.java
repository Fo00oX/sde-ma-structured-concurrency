package sde.ma.structured.concurrency.service;

import org.springframework.stereotype.Service;
import sde.ma.structured.concurrency.model.ResponseModel;

import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.locks.LockSupport;

@Service
public class AggregatorService {

    public ResponseModel aggregate(int delayMs, int fanOut, int payloadBytes) throws InterruptedException, ExecutionException {

        final int safeDelay = Math.max(0, delayMs);
        final int safePayload = Math.max(0, payloadBytes);
        final int safeFanOut = Math.max(0, fanOut);

        final long startNs = System.nanoTime();

        int totalBytes = 0;
        int success = 0;

        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {

            @SuppressWarnings("unchecked")
            StructuredTaskScope.Subtask<Integer>[] tasks =
                    (StructuredTaskScope.Subtask<Integer>[]) new StructuredTaskScope.Subtask<?>[safeFanOut];

            for (int id = 0; id < safeFanOut; id++) {
                final int taskId = id;
                tasks[id] = scope.fork(() -> work(taskId, safeDelay, safePayload));
            }

            scope.join();
            scope.throwIfFailed();

            for (var t : tasks) {
                totalBytes += t.get();
                success++;
            }
        }

        long durationMs = Duration.ofNanos(System.nanoTime() - startNs).toMillis();

        return ResponseModel.builder()
                .fanOut(safeFanOut)
                .success(success)
                .payloadBytes(totalBytes)
                .durationMs(durationMs)
                .build();
    }

    private int work(int id, int delayMs, int payloadBytes) {

        if (delayMs > 0) {
            LockSupport.parkNanos(Duration.ofMillis(delayMs).toNanos());
        }

        return workCpu(id, payloadBytes);
    }

    private int workCpu(int id, int payloadBytes) {

        int n = payloadToMatrixSize(payloadBytes);

        double[] a = new double[n * n];
        double[] b = new double[n * n];
        double[] c = new double[n * n];

        for (int idx = 0; idx < n * n; idx++) {
            a[idx] = detValue(id, idx);
            b[idx] = detValue(id ^ 0x9E37, idx);
        }

        for (int i = 0; i < n; i++) {
            int iRow = i * n;
            for (int k = 0; k < n; k++) {
                double aik = a[iRow + k];
                int kRow = k * n;
                for (int j = 0; j < n; j++) {
                    c[iRow + j] += aik * b[kRow + j];
                }
            }
        }

        long checksum = 0L;
        for (int i = 0; i < c.length; i += (n + 1)) {
            checksum = checksum * 31 + Double.doubleToRawLongBits(c[i]);
        }

        return payloadBytes + (int) (checksum & 0xFF);
    }

    private int payloadToMatrixSize(int payload) {

        int n = 32 + (payload / 512);
        if (n < 32) n = 32;
        if (n > 256) n = 256;
        return n;
    }

    private double detValue(int seed, int idx) {

        long x = (((long) seed) << 32) ^ idx;

        x ^= (x >>> 33);
        x *= 0xff51afd7ed558ccdL;
        x ^= (x >>> 33);

        return ((x & 0xFFFFL) / 65535.0) - 0.5;
    }
}