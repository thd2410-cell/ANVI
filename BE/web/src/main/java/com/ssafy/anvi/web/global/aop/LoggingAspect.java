package com.ssafy.anvi.web.global.aop;

import com.ssafy.anvi.web.global.exception.BusinessException;
import com.ssafy.anvi.web.global.exception.ErrorCode;
import com.ssafy.anvi.web.global.logging.LogMessageUtil;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    @Around(
            "execution(* com.ssafy.anvi.web.domain..controller..*(..)) || " +
                    "execution(* com.ssafy.anvi.web.domain..service..*(..))"
    )
    public Object logMethodExecution(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.currentTimeMillis();

        String className = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();

        log.info(LogMessageUtil.start(className, methodName));

        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;
            log.info(LogMessageUtil.end(className, methodName, duration));

            return result;
        } catch (BusinessException e) {
            if (e.getErrorCode() == ErrorCode.INVALID_REFRESH_TOKEN) {
                throw e;
            }

            long duration = System.currentTimeMillis() - startTime;
            log.warn(LogMessageUtil.warn(className, methodName, duration, e.getMessage()));

            throw e;
        } catch (IllegalArgumentException e) {
            long duration = System.currentTimeMillis() - startTime;
            log.warn(LogMessageUtil.warn(className, methodName, duration, e.getMessage()));

            throw e;
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error(LogMessageUtil.error(className, methodName, duration, e.getMessage()), e);

            throw e;
        }
    }
}
