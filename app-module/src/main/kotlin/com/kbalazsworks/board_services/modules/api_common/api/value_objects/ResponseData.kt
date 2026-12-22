package com.kbalazsworks.board_services.modules.api_common.api.value_objects

data class ResponseData<T>(val data: T?, val success: Boolean, val errorCode: Int)
