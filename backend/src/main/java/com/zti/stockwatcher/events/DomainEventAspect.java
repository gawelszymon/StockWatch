package com.zti.stockwatcher.events;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

// Aspekt AOP:
// - przechwytuje metody oznaczone @TrackEvent,
// - publikuje DomainEvent z wynikiem wykonania,
// - zapisuje zdarzenie w logach (INFO/WARN) do debugowania i śledzenia.
@Aspect
@Component
public class DomainEventAspect {
    private static final Logger logger = LoggerFactory.getLogger(DomainEventAspect.class);
    private final ApplicationEventPublisher eventPublisher;

    public DomainEventAspect(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Around("@annotation(trackEvent)")
    public Object aroundTrackedMethod(ProceedingJoinPoint joinPoint, TrackEvent trackEvent) throws Throwable {
        String eventName = trackEvent.value();
        try {
            Object result = joinPoint.proceed();
            eventPublisher.publishEvent(new DomainEvent(eventName, true, "ok", OffsetDateTime.now()));
            return result;
        } catch (Throwable ex) {
            eventPublisher.publishEvent(new DomainEvent(eventName, false, ex.getMessage(), OffsetDateTime.now()));
            throw ex;
        }
    }

    @org.springframework.context.event.EventListener
    public void onDomainEvent(DomainEvent event) {
        if (event.success()) {
            logger.info("EVENT name={} status=success ts={}", event.name(), event.timestamp());
        } else {
            logger.warn("EVENT name={} status=failure message={} ts={}",
                    event.name(), event.message(), event.timestamp());
        }
    }
}
