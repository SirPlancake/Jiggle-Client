package dev.sirplancake.client.util;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;

object DownloadUtil {
    private const val STALL_SECONDS: Long = 15L;

    private class Listener<T>(private val Target: HttpResponse.BodySubscriber<T>, private val HeardAt: AtomicLong) : HttpResponse.BodySubscriber<T> by Target {
        override fun onNext(Parts: MutableList<ByteBuffer>) {
            HeardAt.set(System.nanoTime());
            Target.onNext(Parts);
        }
    }

    fun <T> Send(Client: HttpClient, Request: HttpRequest, Handler: HttpResponse.BodyHandler<T>): HttpResponse<T> {
        val HeardAt: AtomicLong = AtomicLong(System.nanoTime());
        val Answer: CompletableFuture<HttpResponse<T>> = Client.sendAsync(Request) {
            Headers: HttpResponse.ResponseInfo ->
            HeardAt.set(System.nanoTime());
            Listener(Handler.apply(Headers), HeardAt);
        };
        try {
            while (!Finished(Answer)) {
                if (System.nanoTime() - HeardAt.get() > TimeUnit.SECONDS.toNanos(STALL_SECONDS)) throw HttpTimeoutException("the download stopped");
            }
            return Answer.get();
        } catch (Problem: ExecutionException) {
            throw Problem.cause ?: Problem;
        } finally {
            Answer.cancel(true);
        }
    }

    private fun Finished(Answer: CompletableFuture<*>): Boolean {
        try {
            Answer.get(1L, TimeUnit.SECONDS);
            return true;
        } catch (_: TimeoutException) {
            return false;
        }
    }
}
