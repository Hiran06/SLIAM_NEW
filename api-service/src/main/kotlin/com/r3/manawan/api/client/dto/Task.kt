package com.r3.manawan.api.client.dto

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import com.r3.manawan.api.model.Task

/**
 * @property cronExpression an expression that schedules tasks to run periodically at a specified date/time.
 * @property flowClassname the name of the flow that will be executed.
 * @property data a map that contains the flow constructor parameters.
 *   The key is the type of the class and the values are the constructor parameters of the class
 *   ```
 *   Example:
 *      mapOf(
 *          "com.r3.manawan.cordapp.states.TokenRating" to listOf("creditRating" to "String1", "esgRating" to "String1")
 *      )
 *   ```
 */
data class TaskDefinition(
    val cronExpression: String,
    val flowClassname: String,
    val data: Map<String, Map<String, Any>>
)

fun TaskDefinition.toTask(id: String) = Task(
    id = id,
    cronExpression = cronExpression,
    flowClassname = flowClassname,
    attributes = ObjectMapper().writeValueAsString(data)
)

fun Task.toTaskDefinition() = TaskDefinition(
    cronExpression = cronExpression,
    flowClassname = flowClassname,
    data = ObjectMapper().readValue<Map<String, Map<String, Any>>>(
        attributes,
        object : TypeReference<Map<String, Map<String, Any>>>() {}
    )
)