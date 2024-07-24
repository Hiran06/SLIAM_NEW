package com.r3.ncr.api.health

import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.aspectj.lang.annotation.Pointcut
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Aspect
@Component
class NCRAspect {
    val logger: Logger = LoggerFactory.getLogger("NCRAspect")

    @Pointcut("@annotation(logExecutionTime)")
    fun logExecutionTimePointcut(logExecutionTime:LogExecutionTime) {}

    @Suppress("TooGenericExceptionCaught")
    @Around("logExecutionTimePointcut(logExecutionTime)")
    fun logExecutionTime(joinPoint: ProceedingJoinPoint, logExecutionTime:LogExecutionTime): Any {
        val start = System.currentTimeMillis()
        val signature = joinPoint.signature.toShortString()
        val result = try {
            with(StringBuilder("######################### start -> Executing $signature, ")) {
                logger.info(toString())
            }
            joinPoint.proceed()
        } catch (throwable: Throwable) {
            logger.error("*** Exception during executing $signature,", throwable)
            printDuration(signature, start)
            throw throwable
        }
        printDuration(signature, start)
        return result
    }

    private fun printDuration(signature:String, start:Long) {
        val duration = System.currentTimeMillis() - start
        logger.info("#########################  end -> Finished executing: $signature |  duration: $duration ms")
    }
}