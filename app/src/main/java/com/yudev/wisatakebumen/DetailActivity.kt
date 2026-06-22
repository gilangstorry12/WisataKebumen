package com.yudev.wisatakebumen

import android.content.Intent
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import coil.load
import java.io.File

class DetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        // 🔥 PERBAIKAN CARA AMBIL PARCELABLE DARI INTENT (SUPAYA ATRIBUT HARGA BARU TIDAK HILANG)
        val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("data", Wisata::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra<Wisata>("data")
        }

        val lat = data?.lat ?: 0.0
        val lng = data?.lng ?: 0.0

        val userLat = intent.getDoubleExtra("userLat", 0.0)
        val userLng = intent.getDoubleExtra("userLng", 0.0)

        findViewById<TextView>(R.id.tvNama).text = data?.nama
        findViewById<TextView>(R.id.tvDeskripsi).text = data?.deskripsi

        // --- SELEKSI LOAD GAMBAR URL / LOKAL UPLOAD ---
        val imgDetail = findViewById<ImageView>(R.id.imgDetail)
        val imagePath = data?.image ?: ""

        if (imagePath.startsWith("http")) {
            imgDetail.load(imagePath)
        } else if (imagePath.isNotEmpty()) {
            val fileGambar = File(imagePath)
            if (fileGambar.exists()) {
                imgDetail.setImageURI(Uri.fromFile(fileGambar))
            }
        }
        // ----------------------------------------------

        val tvJarak = findViewById<TextView>(R.id.tvJarak)
        if (userLat != 0.0 && userLng != 0.0) {
            val result = FloatArray(1)
            Location.distanceBetween(userLat, userLng, lat, lng, result)
            tvJarak.text = String.format("📍 %.2f km", result[0] / 1000)
        } else {
            tvJarak.text = "📍 Lokasi tidak tersedia"
        }

        val btnMap = findViewById<Button>(R.id.btnMap)
        val btnNav = findViewById<Button>(R.id.btnNav)

        if (lat == 0.0 || lng == 0.0) {
            btnMap.isEnabled = false
            btnNav.isEnabled = false
            Toast.makeText(this, "Koordinat belum diisi", Toast.LENGTH_SHORT).show()
        }

        // Buka Google Maps titik lokasi wisata
        btnMap.setOnClickListener {
            val mapUri = Uri.parse("geo:$lat,$lng?q=" + Uri.encode(data?.nama))
            val intent = Intent(Intent.ACTION_VIEW, mapUri)
            intent.setPackage("com.google.android.apps.maps")
            if (intent.resolveActivity(packageManager) != null) {
                startActivity(intent)
            } else {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")))
            }
        }

        // Menampilkan Jam Operasional
        val tvJam = findViewById<TextView>(R.id.tvJam)
        val jamBuka = data?.jamBuka ?: "-"
        val jamTutup = data?.jamTutup ?: "-"
        tvJam.text = "🕒 Jam Operasional: $jamBuka - $jamTutup"

        // Navigasi rute berkendara langsung
        btnNav.setOnClickListener {
            val gmapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lng"))
            gmapsIntent.setPackage("com.google.android.apps.maps")
            if (gmapsIntent.resolveActivity(packageManager) != null) {
                startActivity(gmapsIntent)
            } else {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"))
                startActivity(webIntent)
            }
        }

        // Tombol Pemesanan Tiket Wisata
        val btnPesanTiket = findViewById<Button>(R.id.btnPesanTiket)
        btnPesanTiket.setOnClickListener {
            if (data != null) {
                val intentTiket = Intent(this, PesanTiketActivity::class.java)

                // 🔥 KIRIM DATA SECARA SPESIFIK DAN AKURAT KEMBALI KE PESANTIKETACTIVITY
                intentTiket.putExtra("namaWisata", data.nama)
                intentTiket.putExtra("hargaWisata", data.hargaTiket)

                startActivity(intentTiket)
            } else {
                Toast.makeText(this, "Data wisata tidak valid", Toast.LENGTH_SHORT).show()
            }
        }
    }
}