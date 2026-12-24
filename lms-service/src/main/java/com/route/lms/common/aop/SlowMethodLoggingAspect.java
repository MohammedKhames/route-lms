package com.route.lms.common.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Slf4j
@Aspect
@Component
public class SlowMethodLoggingAspect {

    private final long thresholdMillis;

    public SlowMethodLoggingAspect(@Value("${app.aop.slow-method-threshold:500ms}") Duration threshold) {
        this.thresholdMillis = threshold.toMillis();
    }

    @Around("within(com.route.lms..service..*)")
    public Object logSlowMethods(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.nanoTime();
        try {
            return joinPoint.proceed();
        } finally {
            long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
            if (elapsedMillis > thresholdMillis) {
                log.warn("Slow method {} took {} ms", joinPoint.getSignature().toShortString(), elapsedMillis);
            }
        }
    }
}