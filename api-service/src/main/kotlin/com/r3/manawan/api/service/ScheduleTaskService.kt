package com.r3.manawan.api.service

import com.r3.manawan.api.client.dto.TaskDefinition
import com.r3.manawan.api.client.dto.toTask
import com.r3.manawan.api.client.dto.toTaskDefinition
import com.r3.manawan.api.model.Task
import com.r3.manawan.api.repository.TaskRepository
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ScheduledFuture
import kotlin.reflect.KClass
import net.corda.client.rpc.CordaRPCConnection
import net.corda.core.flows.FlowLogic
import net.corda.core.messaging.CordaRPCOps
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.context.event.ContextRefreshedEvent
import org.springframework.context.event.EventListener
import org.springframework.scheduling.TaskScheduler
import org.springframework.scheduling.support.CronTrigger

interface ScheduleTaskService {
    fun createAndScheduleATask(taskDefinition: TaskDefinition): String
    fun removeScheduledTask(taskId: String)
    fun listScheduledTasks(): List<Task>
}

class ScheduleTaskServiceImpl(
    private val scheduler: TaskScheduler,
    private val conn: CordaRPCConnection,
    private val taskRepository: TaskRepository
) : ScheduleTaskService {

    private val tasks: MutableMap<String, ScheduledFuture<*>?> = mutableMapOf()

    override fun createAndScheduleATask(taskDefinition: TaskDefinition): String {
        val taskId = UUID.randomUUID().toString()
        taskRepository.save(taskDefinition.toTask(taskId))
        scheduleATask(taskId, taskDefinition)
        return taskId
    }

    override fun removeScheduledTask(taskId: String) {
        tasks[taskId]?.cancel(true)
        tasks.remove(taskId)
        taskRepository.deleteById(taskId)
    }

    override fun listScheduledTasks(): List<Task> = taskRepository.findAll()

    @EventListener(ContextRefreshedEvent::class)
    fun contextRefreshedEvent() {
        taskRepository.findAll().forEach { scheduleATask(it.id!!, it.toTaskDefinition()) }
    }

    private fun scheduleATask(taskId: String, taskDefinition: TaskDefinition) {
        val constructorParameters = taskDefinition.data.map { (key, value) ->
            mapToObject(value, Class.forName(key).kotlin)
        }
        val scheduledTask = scheduler.schedule(
            ScheduleTaskRunner(conn.proxy, taskDefinition, constructorParameters),
            CronTrigger(taskDefinition.cronExpression, TimeZone.getTimeZone(TimeZone.getDefault().id))
        )
        tasks[taskId] = scheduledTask
    }

    class ScheduleTaskRunner(
        private val rpcProxy: CordaRPCOps,
        private val taskDefinition: TaskDefinition,
        private val constructorParameters: List<Any>
    ) : Runnable {
        @Suppress("UNCHECKED_CAST")
        override fun run() {
            rpcProxy.startFlowDynamic(
                Class.forName(taskDefinition.flowClassname) as Class<out FlowLogic<*>>,
                *(constructorParameters).toTypedArray()
            )
        }
    }
}

class StubScheduleTaskService(
    private val scheduler: TaskScheduler,
    private val taskRepository: TaskRepository
) : ScheduleTaskService {

    private val tasks: MutableMap<String, ScheduledFuture<*>?> = mutableMapOf()

    override fun createAndScheduleATask(taskDefinition: TaskDefinition): String {
        val taskId = UUID.randomUUID().toString()
        taskRepository.save(taskDefinition.toTask(taskId))
        val scheduledTask = scheduler.schedule(
            ScheduleTaskRunner(),
            CronTrigger(taskDefinition.cronExpression, TimeZone.getTimeZone(TimeZone.getDefault().id))
        )
        tasks[taskId] = scheduledTask
        return taskId
    }

    override fun removeScheduledTask(taskId: String) {
        tasks[taskId]?.cancel(true)
        tasks.remove(taskId)
        taskRepository.deleteById(taskId)
    }

    override fun listScheduledTasks(): List<Task> = taskRepository.findAll()

    class ScheduleTaskRunner() : Runnable {
        private val logger: Logger = LoggerFactory.getLogger(ScheduleTaskRunner::class.java)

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