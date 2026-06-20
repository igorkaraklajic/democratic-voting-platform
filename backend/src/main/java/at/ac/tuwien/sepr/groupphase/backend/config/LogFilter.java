package at.ac.tuwien.sepr.groupphase.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * ServletFilter to log every request.
 */
public class LogFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(LogFilter.class);
    private static final DecimalFormat requestRuntimeFormat = new DecimalFormat("#.###", DecimalFormatSymbols.getInstance(Locale.ENGLISH));
    private static final long nanosecondsPerMs = 1_000_000L;
    private static final List<String> mutedPaths = Arrays.asList(
        "/swagger-ui/",
        "/swagger.yaml"
    );


    @Override
    public void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) {
        log.trace("doFilterInternal(method={}, path={})", request.getMethod(), request.getRequestURI());

        long runtime = -1L;
        boolean shouldLog = shouldLog(request);
        if (shouldLog) {
            populateMdc(request);
            beforeRequest(request);
        }
        try {
            //keep timestamp
            runtime = System.nanoTime();
            //do the work
            filterChain.doFilter(request, response);
        } catch (ServletException | IOException e) {
            log.error("Request filter failed for method={} path={}", request.getMethod(), request.getRequestURI(), e);
            throw new RuntimeException(e);
        } finally {
            //runtime = end - start
            runtime = System.nanoTime() - runtime;
            if (shouldLog) {
                afterRequest(request, response, runtime);
            }
            MDC.clear();
        }
    }

    private void beforeRequest(HttpServletRequest request) {
        log.trace("beforeRequest(method={}, path={})", request.getMethod(), request.getRequestURI());

        StringBuilder b = getUrlString(">>> ", request);
        String agent = request.getHeader("User-Agent");
        if (agent != null) {
            b.append(" UA=").append(agent);
        }
        logWithRightCategory(200, b.toString());
    }

    private void afterRequest(HttpServletRequest request, HttpServletResponse response, long runtime) {
        log.trace("afterRequest(method={}, path={})", request.getMethod(), request.getRequestURI());

        StringBuilder b = getUrlString("<<< ", request);
        int logStatus = HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        if (response != null) {
            logStatus = response.getStatus();
            MDC.put("status", "" + logStatus);
            b.append(" status=").append(logStatus);
        } else {
            b.append(" NO RESPONSE");
        }
        String time = requestRuntimeFormat.format(runtime / nanosecondsPerMs);
        MDC.put("duration", time);
        b.append(" time=").append(time).append("ms");
        logWithRightCategory(logStatus, b.toString());
    }

    private void populateMdc(HttpServletRequest request) {
        log.trace("populateMdc(method={}, path={})", request.getMethod(), request.getRequestURI());

        String forwarded = request.getHeader("X-Forwarded-For");
        MDC.put("ip", forwarded != null ? forwarded : request.getRemoteAddr());
        //correlation-electionId if none is set
        if (MDC.get("r") == null) {
            MDC.put("r", generateRequestId());
        }
        MDC.put("http_request_method", request.getMethod());
        MDC.put("http_request_url", request.getRequestURI());
        MDC.put("http_request_query", request.getQueryString());
        MDC.put("http_request_ua", request.getHeader("User-Agent"));
    }

    private String generateRequestId() {
        log.trace("generateRequestId()");

        String uuid = UUID.randomUUID().toString();
        return uuid.substring(uuid.lastIndexOf("-") + 1);
    }

    private StringBuilder getUrlString(String prefix, HttpServletRequest request) {
        log.trace("getUrlString(prefix={}, method={}, path={})", prefix, request.getMethod(), request.getRequestURI());

        StringBuilder b = new StringBuilder(prefix)
            .append(request.getMethod())
            .append(" ")
            .append(request.getRequestURI());
        String qs = request.getQueryString();
        if (qs != null) {
            b.append("?").append(qs);
        }
        return b;
    }

    private boolean shouldLog(HttpServletRequest request) {
        log.trace("shouldLog(method={}, path={})", request.getMethod(), request.getRequestURI());

        if (log.isTraceEnabled()) {
            return true;
        }

        String url = request.getRequestURI();
        return mutedPaths.stream().noneMatch(url::startsWith);
    }

    private void logWithRightCategory(int status, String logMsg) {
        log.trace("logWithRightCategory(status={})", status);

        int category = status / 100;
        switch (category) {
            case 1, 2, 3 -> log.info(logMsg);
            case 4 -> log.warn(logMsg);
            default -> log.error(logMsg);
        }
    }

}
