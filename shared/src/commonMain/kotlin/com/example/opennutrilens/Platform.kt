package com.example.opennutrilens

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
