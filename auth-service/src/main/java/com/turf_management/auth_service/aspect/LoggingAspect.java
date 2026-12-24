package com.turf_management.auth_service.aspect;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.turf_management.auth_service.dto.auth.LoginRequest;
import com.turf_management.auth_service.dto.auth.RegisterRequest;

@Aspect
@Component
public class LoggingAspect {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(LoggingAspect.class);

    private static final Set<Class<?>> SENSITIVE_TYPES =
            Set.of(
                    LoginRequest.class,
                    RegisterRequest.class
            );

    @Around(
        "execution(* com.turf_management.auth_service.controller..*(..))"
        + " || execution(* com.turf_management.auth_service.service..*(..))"
    )
    public Object logExecution(                                 //Advice
            ProceedingJoinPoint joinPoint)
            throws Throwable {

        long startTime = System.currentTimeMillis();

        MethodSignature methodSignature =
                (MethodSignature) joinPoint.getSignature();

        String className =
                methodSignature.getDeclaringType()
                        .getSimpleName();

        String methodName =
                methodSignature.getName();

        String safeArgumentSummary =
                buildSafeArgumentSummary(
                        joinPoint.getArgs()
                );

        LOGGER.info(
                "Started class={} method={} arguments={}",
                className,
                methodName,
                safeArgumentSummary
        );

        try {
            Object result = joinPoint.proceed();

            long duration =
                    System.currentTimeMillis() - startTime;

            LOGGER.info(
                    "Completed class={} method={} durationMs={}",
                    className,
                    methodName,
                    duration
            );

            return result;

        } catch (Throwable exception) {

            long duration =
                    System.currentTimeMillis() - startTime;

            LOGGER.error(
                    "Failed class={} method={} durationMs={} exceptionType={} message={}",
                    className,
                    methodName,
                    duration,
                    exception.getClass().getSimpleName(),
                    safeMessage(exception),
                    exception
            );

            throw exception;
        }
    }

    private String buildSafeArgumentSummary(
            Object[] arguments) {

        if (arguments == null
                || arguments.length == 0) {

            return "none";
        }

        return Arrays.stream(arguments)
                .map(this::describeArgumentSafely)
                .collect(Collectors.joining(", "));
    }

    private String describeArgumentSafely(
            Object argument) {

        if (argument == null) {
            return "null";
        }

        if (SENSITIVE_TYPES.contains(
                argument.getClass())) {

            return argument.getClass()
                    .getSimpleName()
                    + "[REDACTED]";
        }

        if (argument instanceof String) {
            return "String[REDACTED]";
        }

        return argument.getClass().getSimpleName();
    }

    private String safeMessage(
            Throwable exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "No safe error message available";
        }

        if (message.length() > 200) {
            return message.substring(0, 200);
        }

        return message;
    }
}