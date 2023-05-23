package com.r3.ncr.api.service

import com.r3.ncr.api.client.dto.TaskDefinition
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.TaskScheduler
import org.springframework.scheduling.support.CronTrigger
import org.springframework.stereotype.Service
import java.util.*
import java.util.concurrent.ScheduledFuture
import kotlin.collections.ArrayList
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableMap
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.first
import kotlin.collections.forEach
import kotlin.collections.get
import kotlin.collections.map
import kotlin.collections.mutableMapOf
import kotlin.collections.set
import kotlin.collections.toMap
import kotlin.reflect.KClass

interface ScheduleTaskService {
    fun createAndScheduleATask(taskDefinition: TaskDefinition): String
    fun removeScheduledTask(taskId: String)
    fun listScheduledTasks(): List<TaskDefinition>
}

@Service
class ScheduleTaskServiceImpl(private val scheduler: TaskScheduler) : ScheduleTaskService {

    private val tasks: MutableMap<String, ScheduledFuture<*>?> = mutableMapOf()
    private val taskDefinitions: MutableMap<String, TaskDefinition> = mutableMapOf()

    override fun createAndScheduleATask(taskDefinition: TaskDefinition): String {
        val taskId = UUID.randomUUID().toString()
        taskDefinitions[taskId] = taskDefinition
        scheduleATask(taskId, taskDefinition)
        return taskId
    }

    override fun removeScheduledTask(taskId: String) {
        tasks[taskId]?.cancel(true)
        tasks.remove(taskId)
        taskDefinitions.remove(taskId)
    }

    override fun listScheduledTasks(): List<TaskDefinition> = ArrayList(taskDefinitions.values)

    @EventListener(ContextRefreshedEvent::class)
    fun contextRefreshedEvent() {
        taskDefinitions.values.forEach { scheduleATask(it.id, it) }
    }

    private fun scheduleATask(taskId: String, taskDefinition: TaskDefinition) {
        val constructorParameters = taskDefinition.data.map { (key, value) ->
            mapToObject(value, Class.forName(key).kotlin)
        }
        val scheduledTask = scheduler.schedule(
            ScheduleTaskRunner(taskDefinition, constructorParameters),
            CronTrigger(taskDefinition.cronExpression, TimeZone.getTimeZone(TimeZone.getDefault().id))
        )
        tasks[taskId] = scheduledTask
    }

    class ScheduleTaskRunner(
        private val taskDefinition: TaskDefinition,
        private val constructorParameters: List<Any>
    ) : Runnable {
        private val logger: Logger = LoggerFactory.getLogger(ScheduleTaskServiceImpl.ScheduleTaskRunner::class.java)
        @Suppress("UNCHECKED_CAST")
        override fun run() {
            logger.info("ScheduleTaskRunner is running....")
        }
    }
}

class StubScheduleTaskService( private val scheduler: TaskScheduler ) : ScheduleTaskService {

    private val tasks: MutableMap<String, ScheduledFuture<*>?> = mutableMapOf()
    private val taskDefinitions: MutableMap<String, TaskDefinition> = mutableMapOf()

    override fun createAndScheduleATask(taskDefinition: TaskDefinition): String {
        val taskId = UUID.randomUUID().toString()
        taskDefinitions[taskId] = taskDefinition
        scheduleATask(taskId, taskDefinition)
        return taskId
    }

    override fun removeScheduledTask(taskId: String) {
        tasks[taskId]?.cancel(true)
        tasks.remove(taskId)
        taskDefinitions.remove(taskId)
    }

    override fun listScheduledTasks(): List<TaskDefinition> = ArrayList(taskDefinitions.values)

    @EventListener(ContextRefreshedEvent::class)
    fun contextRefreshedEvent() {
        taskDefinitions.values.forEach { scheduleATask(it.id, it) }
    }

    private fun scheduleATask(taskId: String, taskDefinition: TaskDefinition) {
        val constructorParameters = taskDefinition.data.map { (key, value) ->
            mapToObject(value, Class.forName(key).kotlin)
        }
        val scheduledTask = scheduler.schedule(
            ScheduleTaskRunner(taskDefinition, constructorParameters),
            CronTrigger(taskDefinition.cronExpression, TimeZone.getTimeZone(TimeZone.getDefault().id))
        )
        tasks[taskId] = scheduledTask
    }

    class ScheduleTaskRunner(
        private val taskDefinition: TaskDefinition,
        private val constructorParameters: List<Any>
    ) : Runnable {
        private val logger: Logger = LoggerFactory.getLogger(ScheduleTaskServiceImpl.ScheduleTaskRunner::class.java)
        @Suppress("UNCHECKED_CAST")
        override fun run() {
            logger.info("ScheduleTaskRunner is running....")
        }
    }

}

/**
 * Convert a map to given object
 * @property parameters a map that contains the class constructor parameters.
 * @property clazz the name of class that will be created
 */
fun <T : Any> mapToObject(parameters: Map<String, Any>, clazz: KClass<T>): T {
    // Get default constructor
    val constructor = clazz.constructors.first()

    // Map constructor parameters to map values
    val args = constructor
        .parameters
        .map { it to parameters[it.name] }
        .toMap()

    // Return object from constructor call
    return constructor.callBy(args)
}