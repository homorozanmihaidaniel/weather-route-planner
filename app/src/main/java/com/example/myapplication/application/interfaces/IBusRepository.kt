package com.example.myapplication.application.interfaces

import com.example.myapplication.domain.entities.AutobuzLive

interface IBusRepository {
    suspend fun getLiveBuses(): List<AutobuzLive>
}
