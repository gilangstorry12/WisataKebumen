package com.yudev.wisatakebumen

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class TambahActivity : AppCompatActivity() {

    private var imageUri: Uri? = null

    // Launch Gallery
    private val ambilGambarGallery = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            findViewById<ImageView>(R.id.imgPreview).setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tambah)

        val etNama = findViewById<EditText>(R.id.etNama)
        val etDeskripsi = findViewById<EditText>(R.id.etDeskripsi)
        val etLat = findViewById<EditText>(R.id.etLat)
        val etLng = findViewById<EditText>(R.id.etLng)
        val etJamBuka = findViewById<EditText>(R.id.etJamBuka)
        val etJamTutup = findViewById<EditText>(R.id.etJamTutup)

        // 🔥 INISIALISASI INPUT HARGA TIKET BARU
        val etHargaTiket = findViewById<EditText>(R.id.etHargaTiket)

        val btnPilihGambar = findViewById<Button>(R.id.btnPilihGambar)

        btnPilihGambar.setOnClickListener {
            ambilGambarGallery.launch("image/*")
        }

        findViewById<Button>(R.id.btnSimpan).setOnClickListener {
            if (imageUri == null) {
                Toast.makeText(this, "Pilih gambar terlebih dahulu!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Salin gambar terpilih ke direktori data lokal aplikasi agar bisa dibaca permanen
            val fileLokal = simpanUriKeInternalStorage(this, imageUri!!)

            if (fileLokal != null) {
                val intent = Intent()
                intent.putExtra("nama", etNama.text.toString())
                intent.putExtra("deskripsi", etDeskripsi.text.toString())

                // Mengirimkan path lokasi file internal dalam bentuk String
                intent.putExtra("image", fileLokal.absolutePath)

                intent.putExtra("lat", etLat.text.toString().toDoubleOrNull() ?: 0.0)
                intent.putExtra("lng", etLng.text.toString().toDoubleOrNull() ?: 0.0)
                intent.putExtra("jamBuka", etJamBuka.text.toString())
                intent.putExtra("jamTutup", etJamTutup.text.toString())

                // 🔥 TITIPKAN HARGA TIKET DINAMIS MENUJU MAINACTIVITY
                intent.putExtra("hargaTiket", etHargaTiket.text.toString().toDoubleOrNull() ?: 0.0)

                setResult(Activity.RESULT_OK, intent)
                finish()
            } else {
                Toast.makeText(this, "Gagal memproses berkas gambar", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Fungsi pembantu membuat duplikasi berkas agar aman dari permission Android
    private fun simpanUriKeInternalStorage(context: Context, uri: Uri): File? {
        return try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            val folderTujuan = File(context.filesDir, "gambar_wisata")
            if (!folderTujuan.exists()) folderTujuan.mkdirs()

            val fileTujuan = File(folderTujuan, "wisata_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(fileTujuan)

            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            fileTujuan
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}