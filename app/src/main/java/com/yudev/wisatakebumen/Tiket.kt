package com.yudev.wisatakebumen

import android.os.Parcelable
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.parcelize.Parcelize

@Parcelize
@Entity(tableName = "tiket")
data class Tiket(
    @PrimaryKey(autoGenerate = true)
    val idTiket: Int = 0,
    val namaWisata: String,
    val namaPemesan: String,
    val jumlahTiket: Int,
    val totalHarga: Double,
    val tanggalKunjungan: String
) : Parcelable