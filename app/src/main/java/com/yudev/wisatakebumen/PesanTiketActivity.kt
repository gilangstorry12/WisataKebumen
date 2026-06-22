package com.yudev.wisatakebumen

import android.app.AlertDialog
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.OutputStream
import kotlin.random.Random

class PesanTiketActivity : AppCompatActivity() {

    private var hargaTiketAsli = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pesan_tiket)

        // 1. Tangkap data dari Intent dengan aman
        val namaWisata = intent.getStringExtra("namaWisata") ?: "Wisata"
        hargaTiketAsli = intent.getDoubleExtra("hargaWisata", 0.0)

        // Log untuk pengecekan di Logcat (Gunakan filter pencarian: "CEK_HARGA")
        android.util.Log.d("CEK_HARGA", "Nama Wisata: $namaWisata, Harga dari Intent: $hargaTiketAsli")

        // 2. Inisialisasi komponen UI
        val tvNamaWisataTiket = findViewById<TextView>(R.id.tvNamaWisataTiket)
        val etNamaPemesan = findViewById<EditText>(R.id.etNamaPemesan)
        val etTanggal = findViewById<EditText>(R.id.etTanggal)
        val etJumlahTiket = findViewById<EditText>(R.id.etJumlahTiket)
        val tvTotalHarga = findViewById<TextView>(R.id.tvTotalHarga)
        val btnKonfirmasiPesan = findViewById<Button>(R.id.btnKonfirmasiPesan)

        // Menampilkan info nama wisata dan harga per orang
        tvNamaWisataTiket.text = "Pesan Tiket: $namaWisata\n(Harga: Rp ${String.format("%,.0f", hargaTiketAsli)}/orang)"

        // 3. Logika TextWatcher untuk menghitung total bayar secara real-time
        etJumlahTiket.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val jumlah = s.toString().toIntOrNull() ?: 0
                val total = jumlah * hargaTiketAsli
                tvTotalHarga.text = "Total Pembayaran: Rp ${String.format("%,.0f", total)}"
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        // 4. Logika Tombol Konfirmasi Pesan
        btnKonfirmasiPesan.setOnClickListener {
            val namaPemesan = etNamaPemesan.text.toString().trim()
            val tanggal = etTanggal.text.toString().trim()
            val jumlahStr = etJumlahTiket.text.toString().trim()

            if (namaPemesan.isEmpty() || tanggal.isEmpty() || jumlahStr.isEmpty()) {
                Toast.makeText(this, "Harap lengkapi semua data!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val jumlah = jumlahStr.toIntOrNull() ?: 0
            if (jumlah <= 0) {
                Toast.makeText(this, "Jumlah tiket harus lebih dari 0!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val total = jumlah * hargaTiketAsli

            // Lanjut ke pop-up pembayaran QR Code
            tampilkanDialogQrBayar(namaWisata, namaPemesan, jumlah, total, tanggal)
        }
    }

    private fun tampilkanDialogQrBayar(namaWisata: String, namaPemesan: String, jumlah: Int, total: Double, tanggal: String) {
        val viewDialog = LayoutInflater.from(this@PesanTiketActivity).inflate(R.layout.dialog_qr_bayar, null)
        val tvDialogTotal = viewDialog.findViewById<TextView>(R.id.tvDialogTotal)

        tvDialogTotal.text = "Total Tagihan: Rp ${String.format("%,.0f", total)}"

        AlertDialog.Builder(this@PesanTiketActivity)
            .setView(viewDialog)
            .setCancelable(false)
            .setPositiveButton("Konfirmasi Selesai") { dialogInterface, _ ->
                // Tutup dialog QR secara bersih agar tidak tumpang tindih berkas window-nya
                dialogInterface.dismiss()

                // PROSES DATABASE DI BACKGROUND THREAD MENGGUNAKAN COROUTINE
                lifecycleScope.launch(Dispatchers.IO) {
                    val db = AppDatabase.getDatabase(this@PesanTiketActivity)
                    val tiketBaru = Tiket(
                        namaWisata = namaWisata,
                        namaPemesan = namaPemesan,
                        jumlahTiket = jumlah,
                        totalHarga = total,
                        tanggalKunjungan = tanggal
                    )
                    db.wisataDao().insertTiket(tiketBaru)

                    // PINDAH KE MAIN THREAD UNTUK LANGSUNG MENAMPILKAN STRUK TIKET
                    withContext(Dispatchers.Main) {
                        tampilkanStrukBukti(namaWisata, namaPemesan, jumlah, total, tanggal)
                    }
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun tampilkanStrukBukti(namaWisata: String, namaPemesan: String, jumlah: Int, total: Double, tanggal: String) {
        try {
            // Gunakan layoutInflater bawaan activity context yang stabil
            val viewStruk = this@PesanTiketActivity.layoutInflater.inflate(R.layout.dialog_struk_tiket, null)

            // Buat Kode Booking Acak 6 Digit
            val randomBookingId = "WST-${Random.nextInt(100000, 999999)}"

            // Mengisi komponen text view secara defensif
            viewStruk.findViewById<TextView>(R.id.tvStrukId)?.text = "Booking ID: $randomBookingId"
            viewStruk.findViewById<TextView>(R.id.tvStrukWisata)?.text = namaWisata
            viewStruk.findViewById<TextView>(R.id.tvStrukNama)?.text = namaPemesan
            viewStruk.findViewById<TextView>(R.id.tvStrukTanggal)?.text = tanggal
            viewStruk.findViewById<TextView>(R.id.tvStrukJumlah)?.text = "$jumlah Tiket"
            viewStruk.findViewById<TextView>(R.id.tvStrukTotal)?.text = "Rp ${String.format("%,.0f", total)}"

            // Gunakan context activity eksplisit untuk membangun AlertDialog
            AlertDialog.Builder(this@PesanTiketActivity)
                .setView(viewStruk)
                .setCancelable(false)
                // 🔥 TAMBAHAN: Tombol untuk menyimpan struk langsung berupa gambar ke galeri
                .setNeutralButton("Simpan ke Galeri") { _, _ ->
                    val bitmapStruk = buatBitmapDariView(viewStruk)
                    simpanBitmapKeGaleri(bitmapStruk, "Struk_${namaWisata.replace(" ", "_")}")
                    finish() // Tutup halaman transaksi setelah berhasil menyimpan gambar
                }
                .setPositiveButton("Selesai & Keluar") { dialog, _ ->
                    dialog.dismiss()
                    finish() // Kembali ke DetailActivity secara bersih
                }
                .show()

        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(
                this@PesanTiketActivity,
                "Gagal memunculkan struk karena: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
            finish()
        }
    }

    // 🔥 FUNGSI PEMBANTU 1: Mengonversi View Layout Menjadi Objek Bitmap Gambar digital
    private fun buatBitmapDariView(view: View): Bitmap {
        view.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)

        val bitmap = Bitmap.createBitmap(view.measuredWidth, view.measuredHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }

    // 🔥 FUNGSI PEMBANTU 2: Menyimpan Hasil Bitmap File ke MediaStore Galeri Perangkat
    private fun simpanBitmapKeGaleri(bitmap: Bitmap, namaFile: String) {
        val namaBerkas = "${namaFile}_${System.currentTimeMillis()}.jpg"
        var outputStream: OutputStream? = null
        val contentResolver = this.contentResolver

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, namaBerkas)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/WisataKebumen")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val imageUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)

        try {
            if (imageUri != null) {
                outputStream = contentResolver.openOutputStream(imageUri)
                if (outputStream != null) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, outputStream)
                    outputStream.flush()
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    contentResolver.update(imageUri, contentValues, null, null)
                }

                Toast.makeText(this, "Struk berhasil disimpan ke Galeri! 📸", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(this, "Gagal membuat path gambar", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Gagal menyimpan gambar: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        } finally {
            try {
                outputStream?.close()
            } catch (ioException: Exception) {
                ioException.printStackTrace()
            }
        }
    }
}