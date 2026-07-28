package com.example.pageflow.core.model

data class FrameState(
    val frameIndex: Int,
    val pageId: Int?,      // null = empty frame
    val loadedAtStep: Int,
    val lastUsedStep: Int
)
