package dzamsheed.uz.xxcback.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** IP bo'yicha oddiy sliding-window cheklovchi (bitta backend nusxasi uchun yetarli). */
@Component
public class ContactRateLimiter {

    private final int maxRequests;
    private final long windowMillis;
    private final Clock clock;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    @Autowired
    public ContactRateLimiter(@Value("${app.contact.rate-limit.max-requests:5}") int maxRequests,
                              @Value("${app.contact.rate-limit.window-minutes:10}") long windowMinutes) {
        this(maxRequests, Duration.ofMinutes(windowMinutes), Clock.systemUTC());
    }

    ContactRateLimiter(int maxRequests, Duration window, Clock clock) {
        this.maxRequests = maxRequests;
        this.windowMillis = window.toMillis();
        this.clock = clock;
    }

    /** @return so'rovga ruxsat berilsa true */
    public boolean tryAcquire(String key) {
        long now = clock.millis();
        if (hits.size() > 10_000) cleanup(now);
        Deque<Long> deque = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && now - deque.peekFirst() >= windowMillis) deque.pollFirst();
            if (deque.size() >= maxRequests) return false;
            deque.addLast(now);
            return true;
        }
    }

    private void cleanup(long now) {
        hits.entrySet().removeIf(e -> {
            synchronized (e.getValue()) {
                Long last = e.getValue().peekLast();
                return last == null || now - last >= windowMillis;
            }
        });
    }
}
