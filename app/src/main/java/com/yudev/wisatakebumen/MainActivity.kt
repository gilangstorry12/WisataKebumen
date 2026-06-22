package com.yudev.wisatakebumen

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var btnTambah: Button
    private lateinit var tvTitle: TextView
    private lateinit var etSearch: EditText

    private lateinit var db: AppDatabase
    private lateinit var list: MutableList<Wisata>
    private lateinit var adapter: WisataAdapter

    private var clickCount = 0

    var userLat = 0.0
    var userLng = 0.0

    private var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rv = findViewById(R.id.rvWisata)
        btnTambah = findViewById(R.id.btnTambah)
        tvTitle = findViewById(R.id.tvTitle)
        etSearch = findViewById(R.id.etSearch)

        db = AppDatabase.getDatabase(this)

        // Buat list kosong terlebih dahulu agar tidak NullPointerException saat inisialisasi adapter
        list = mutableListOf()
        adapter = WisataAdapter(list, isAdmin, this@MainActivity)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        // 🔥 PERBAIKAN: Proses pengecekan & pengisian data dummy dijalankan di Background Thread
        lifecycleScope.launch(Dispatchers.IO) {
            val dataExist = db.wisataDao().getAll()

            if (dataExist.isEmpty()) {
                val listWisataDummy = listOf(
                    Wisata(
                        id = 1,
                        nama = "Pantai Menganti",
                        deskripsi = "Pantai pasir putih terindah di Kebumen dengan tebing karst hijau memukau dan jembatan merah yang ikonik.",
                        image = copyAssetToInternalStorage("menganti.jpg") ?: "",
                        lat = -7.770542,
                        lng = 109.412444,
                        jamBuka = "07:00",
                        jamTutup = "17:00",
                        hargaTiket = 20000.0
                    ),
                    Wisata(
                        id = 2,
                        nama = "Pantai Suwuk",
                        deskripsi = "Pantai berpasir hitam yang luas dengan fasilitas lengkap, area bermain anak, dan replika pesawat Boeing.",
                        image = copyAssetToInternalStorage("suwuk.jpg") ?: "",
                        lat = -7.761895,
                        lng = 109.467823,
                        jamBuka = "07:00",
                        jamTutup = "18:00",
                        hargaTiket = 15000.0
                    ),
                    Wisata(
                        id = 3,
                        nama = "Pantai Karangbolong",
                        deskripsi = "Pantai bersejarah yang terkenal dengan tebing batu karang besar berlubang dan tradisi unduh sarang burung walet.",
                        image = copyAssetToInternalStorage("karangbolong.jpg") ?: "",
                        lat = -7.759412,
                        lng = 109.458641,
                        jamBuka = "06:00",
                        jamTutup = "17:00",
                        hargaTiket = 15000.0
                    ),
                    Wisata(
                        id = 4,
                        nama = "Pantai Petanahan",
                        deskripsi = "Pantai spiritual yang luas dengan ombak khas laut selatan yang besar, dikelilingi hutan pohon cemara udang.",
                        image = copyAssetToInternalStorage("petanahan.jpg") ?: "",
                        lat = -7.737121,
                        lng = 109.605342,
                        jamBuka = "07:00",
                        jamTutup = "17:15",
                        hargaTiket = 10000.0
                    ),
                    Wisata(
                        id = 5,
                        nama = "Pantai Pecaron",
                        deskripsi = "Pantai tersembunyi berjuluk 'The Hidden Paradise', diapit pohon kelapa tinggi dan tebing batuan yang megah.",
                        image = copyAssetToInternalStorage("pecaron.jpg") ?: "",
                        lat = -7.767112,
                        lng = 109.431221,
                        jamBuka = "07:30",
                        jamTutup = "17:00",
                        hargaTiket = 10000.0
                    ),
                    Wisata(
                        id = 6,
                        nama = "Pantai Bopong",
                        deskripsi = "Pantai eksotis yang memiliki laguna air tawar alami di tepi pantai, dikelilingi oleh gumuk pasir yang indah.",
                        image = copyAssetToInternalStorage("bopong.jpg") ?: "",
                        lat = -7.712145,
                        lng = 109.493214,
                        jamBuka = "06:30",
                        jamTutup = "17:30",
                        hargaTiket = 10000.0
                    ),
                    Wisata(
                        id = 7,
                        nama = "Pantai Surumanis",
                        deskripsi = "Pantai berkarang hitam berbatasan langsung dengan perbukitan gersang eksotis, memiliki banyak spot gardu pandang atas laut.",
                        image = copyAssetToInternalStorage("surumanis.jpg") ?: "",
                        lat = -7.771233,
                        lng = 109.398711,
                        jamBuka = "07:00",
                        jamTutup = "17:00",
                        hargaTiket = 15000.0
                    )
                )

                // 🔥 PERBAIKAN: Menggunakan kata hubung 'in' dan fungsi 'insert' yang sesuai DAO Anda
                for (wisata in listWisataDummy) {
                    db.wisataDao().insert(wisata)
                }
            }

            // Ambil semua data setelah proses penambahan selesai, lalu perbarui UI di Main Thread
            val dataTerbaru = db.wisataDao().getAll()
            withContext(Dispatchers.Main) {
                list.clear()
                list.addAll(dataTerbaru)
                adapter.notifyDataSetChanged()
            }
            withContext(Dispatchers.Main) {
                list.clear()
                list.addAll(dataTerbaru)
                adapter.notifyDataSetChanged()

                // 🔥 PASANG DETEKTOR INI
                if (list.isEmpty()) {
                    Toast.makeText(this@MainActivity, "Database KOSONG! Data gagal masuk.", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this@MainActivity, "Data BERHASIL di-load: ${list.size} item!", Toast.LENGTH_LONG).show()
                }
            }
        }

        btnTambah.visibility = View.GONE

        // 🔍 SEARCH
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {}
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s.toString())
            }
        })

        tvTitle.setOnClickListener {
            clickCount++
            if (clickCount >= 10) {
                clickCount = 0
                showLogin()
            }
        }

        btnTambah.setOnClickListener {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(this, TambahActivity::class.java), 1)
        }

        getUserLocation()
    }

    private fun getUserLocation() {
        val fused = LocationServices.getFusedLocationProviderClient(this)

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                1
            )
            return
        }

        fused.lastLocation.addOnSuccessListener {
            if (it != null) {
                userLat = it.latitude
                userLng = it.longitude
            }
        }
    }

    private fun showLogin() {
        val input = EditText(this)

        AlertDialog.Builder(this)
            .setTitle("Login Admin")
            .setView(input)
            .setPositiveButton("Login") { _, _ ->
                if (input.text.toString() == "admin123") {
                    isAdmin = true

                    btnTambah.visibility = View.VISIBLE
                    adapter = WisataAdapter(list, true, this@MainActivity)
                    rv.adapter = adapter

                    Toast.makeText(this, "Admin aktif 🔥", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this, "Password salah ❌", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 1 && resultCode == RESULT_OK) {
            val wisata = Wisata(
                nama = data?.getStringExtra("nama") ?: "",
                deskripsi = data?.getStringExtra("deskripsi") ?: "",
                image = data?.getStringExtra("image") ?: "",
                lat = data?.getDoubleExtra("lat", 0.0) ?: 0.0,
                lng = data?.getDoubleExtra("lng", 0.0) ?: 0.0,
                jamBuka = data?.getStringExtra("jamBuka") ?: "08:00",
                jamTutup = data?.getStringExtra("jamTutup") ?: "16:00",
                hargaTiket = data?.getDoubleExtra("hargaTiket", 0.0) ?: 0.0
            )

            // 🔥 PERBAIKAN: Proses database di onActivityResult dibungkus Coroutine agar tidak ANR/Crash
            lifecycleScope.launch(Dispatchers.IO) {
                db.wisataDao().insert(wisata)
                val dataTerbaru = db.wisataDao().getAll()

                withContext(Dispatchers.Main) {
                    list.clear()
                    list.addAll(dataTerbaru)
                    adapter.notifyDataSetChanged()
                    Toast.makeText(this@MainActivity, "Wisata baru berhasil disimpan!", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onBackPressed() {
        if (isAdmin) {
            isAdmin = false

            btnTambah.visibility = View.GONE
            adapter = WisataAdapter(list, false, this@MainActivity)
            rv.adapter = adapter

            Toast.makeText(this, "Keluar dari mode admin", Toast.LENGTH_SHORT).show()
        } else {
            @Suppress("DEPRECATION")
            super.onBackPressed()
        }
    }

    private fun copyAssetToInternalStorage(fileName: String): String? {
        return try {
            val folderTujuan = File(this.filesDir, "gambar_wisata")
            if (!folderTujuan.exists()) folderTujuan.mkdirs()

            val fileTujuan = File(folderTujuan, fileName)
            if (fileTujuan.exists()) return fileTujuan.absolutePath

            this.assets.open(fileName).use { inputStream ->
                FileOutputStream(fileTujuan).use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            fileTujuan.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}