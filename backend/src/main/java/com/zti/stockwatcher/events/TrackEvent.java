package com.zti.stockwatcher.events;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Adnotacja do oznaczania metod biznesowych, które mają być automatycznie śledzone
// przez aspekt AOP (DomainEventAspect) jako zdarzenia success/failure.
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface TrackEvent {
    String value();
}
