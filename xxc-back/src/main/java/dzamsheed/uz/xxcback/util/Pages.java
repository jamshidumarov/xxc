package dzamsheed.uz.xxcback.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Sahifalash parametrlarini xavfsiz chegaralarga keltiradi (size=1000000 kabi so'rovlardan himoya). */
public final class Pages {

    public static final int MAX_SIZE = 100;

    private Pages() {}

    public static Pageable of(int page, int size, Sort sort) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_SIZE);
        return PageRequest.of(safePage, safeSize, sort);
    }

    public static Pageable of(int page, int size) {
        return of(page, size, Sort.unsorted());
    }
}
