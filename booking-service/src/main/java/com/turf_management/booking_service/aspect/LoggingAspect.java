package com.turf_management.booking_service.aspect;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class LoggingAspect {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(
                    LoggingAspect.class
            );

    @Around(
            "execution(* com.turf_management.booking_service.controller..*(..))"
            + " || execution(* com.turf_management.booking_service.service..*(..))"
    )
    public Object logExecution(
            ProceedingJoinPoint joinPoint)
            throws Throwable {

        long startTime = System.nanoTime();

        MethodSignature signature =
                (MethodSignature)
                        joinPoint.getSignature();

        String className =
                signature.getDeclaringType()
                        .getSimpleName();

        String methodName =
                signature.getName();

        LOGGER.info(
                "Started class={} method={}",
                className,
                methodName
        );

        try {
            Object result = joinPoint.proceed();

            LOGGER.info(
                    "Completed class={} method={} durationMs={}",
                    className,
                    methodName,
                    elapsedMilliseconds(startTime)
            );

            return result;

        } catch (Throwable exception) {

            LOGGER.error(
                    "Failed class={} method={} durationMs={} exceptionType={} message={}",
                    className,
                    methodName,
                    elapsedMilliseconds(startTime),
                    exception.getClass()
                            .getSimpleName(),
                    exception.getMessage(),
                    exception
            );

            throw exception;
        }
    }

    private long elapsedMilliseconds(
            long startTime) {

        return (
                System.nanoTime() - startTime
        ) / 1_000_000;
    }
}