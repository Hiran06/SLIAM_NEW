package com.r3.manawan.api.controller

import com.r3.manawan.api.client.dto.TaskDefinition
import com.r3.manawan.api.model.Task
import com.r3.manawan.api.service.ScheduleTaskService
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/schedule")
open class SchedulingController(private val scheduleTaskService: ScheduleTaskService) {

    @PostMapping
    open fun scheduleATask(@RequestBody taskDefinition: TaskDefinition): String =
        scheduleTaskService.createAndScheduleATask(taskDefinition)

    @GetMapping
    open fun listScheduledTasks(): List<Task> = scheduleTaskService.listScheduledTasks()

    @DeleteMapping(path = ["/{id}"])
    open fun removeJob(@PathVariable id: String) = scheduleTaskService.removeScheduledTask(id)
}