package com.r3.ncr.api.client.dto

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper

/**
 * @property cronExpression an expression that schedules tasks to run periodically at a specified date/time.
 * @property flowClassname the name of the flow that will be executed.
 * @property data a map that contains the flow constructor parameters.
 *   ```
 */
data class TaskDefinition(
    val id: String,
    val cronExpression: String,
    val scheduleJobClassName: String,
    val data: Map<String, Map<String, Any>>
)