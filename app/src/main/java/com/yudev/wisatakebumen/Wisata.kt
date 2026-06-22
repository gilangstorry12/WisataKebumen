package com.yudev.wisatakebumen

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "wisata")
data class Wisata(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val nama: String,
    val deskripsi: String,
    val image: String,
    val lat: Double,
    val lng: Double,
    val jamBuka: String = "08:00",
    val jamTutup: String = "16:00",
    val hargaTiket: Double = 0.0 // 🔥 TAMBAHAN BARU
) : Parcelable