package com.chrxw.purenga.utils.data

data class PageHighlight(
    val threadId: String?,
    val anonymousToken: String?,
    val ownerPostIds: List<String>,
    val anonymousPosts: List<Pair<String, String>>,
    var anonymousName: String?,
)