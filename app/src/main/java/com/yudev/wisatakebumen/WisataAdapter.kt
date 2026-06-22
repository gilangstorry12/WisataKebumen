package com.yudev.wisatakebumen

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.view.*
import android.widget.*
import androidx.recyclerview.widget.RecyclerView
import coil.load
import java.io.File

class WisataAdapter(
    private val list: MutableList<Wisata>,
    private val isAdmin: Boolean,
    private val mainActivity: MainActivity
) : RecyclerView.Adapter<WisataAdapter.ViewHolder>() {

    private var filteredList = list.toMutableList()

    class ViewHolder(v: View) : RecyclerView.ViewHolder(v) {
        val nama: TextView = v.findViewById(R.id.tvNama)
        val deskripsi: TextView = v.findViewById(R.id.tvDeskripsi)
        val img: ImageView = v.findViewById(R.id.imgWisata)
        val jarak: TextView = v.findViewById(R.id.tvJarak)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_wisata, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = filteredList[position]

        holder.nama.text = data.nama
        holder.deskripsi.text = data.deskripsi

        // 🔥 LOGIKA DETEKSI DAN PEMUATAN GAMBAR (URL / FILE UPLOAD LOKAL)
        if (data.image.startsWith("http")) {
            // Jika data menggunakan URL internet (data dummy bawaan)
            holder.img.load(data.image)
        } else if (data.image.isNotEmpty()) {
            // Jika data menggunakan file path lokal hasil upload admin
            val fileGambar = File(data.image)
            if (fileGambar.exists()) {
                holder.img.setImageURI(Uri.fromFile(fileGambar))
            } else {
                // Placeholder jika file fisik di penyimpanan internal tidak ditemukan
                holder.img.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        } else {
            holder.img.setImageResource(android.R.drawable.ic_menu_gallery)
        }

        val userLat = mainActivity.userLat
        val userLng = mainActivity.userLng

        if (userLat != 0.0 && userLng != 0.0) {
            val result = FloatArray(1)
            Location.distanceBetween(userLat, userLng, data.lat, data.lng, result)
            val km = result[0] / 1000
            holder.jarak.text = "📍 ${"%.2f".format(km)} km"
        } else {
            holder.jarak.text = "📍 - km"
        }

        holder.itemView.setOnClickListener {
            val context = it.context

            if (isAdmin) {
                showAdminDialog(context, position)
            } else {
                val intent = Intent(context, DetailActivity::class.java)
                intent.putExtra("data", data)
                intent.putExtra("userLat", mainActivity.userLat)
                intent.putExtra("userLng", mainActivity.userLng)
                context.startActivity(intent)
            }
        }
    }

    override fun getItemCount(): Int = filteredList.size

    fun filter(q: String) {
        filteredList = if (q.isEmpty()) {
            list.toMutableList()
        } else {
            list.filter {
                it.nama.contains(q, true) || it.deskripsi.contains(q, true)
            }.toMutableList()
        }
        notifyDataSetChanged()
    }

    private fun showAdminDialog(context: Context, position: Int) {
        val options = arrayOf("✏️ Edit", "🗑️ Hapus")

        AlertDialog.Builder(context)
            .setTitle("Mode Admin")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showEditDialog(context, position)
                    1 -> {
                        val realItem = filteredList[position]
                        val db = AppDatabase.getDatabase(context)
                        db.wisataDao().delete(realItem)

                        list.remove(realItem)
                        filter("")

                        Toast.makeText(context, "Data dihapus", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun showEditDialog(context: Context, position: Int) {
        val data = filteredList[position]

        val layout = LinearLayout(context)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(45, 20, 45, 20)

        val etNama = EditText(context).apply {
            hint = "Nama"
            setText(data.nama)
        }

        val etDeskripsi = EditText(context).apply {
            hint = "Deskripsi"
            setText(data.deskripsi)
        }

        val etImage = EditText(context).apply {
            hint = "Path / URL Gambar"
            setText(data.image)
        }

        val etLat = EditText(context).apply {
            hint = "Latitude"
            setText(data.lat.toString())
        }

        val etLng = EditText(context).apply {
            hint = "Longitude"
            setText(data.lng.toString())
        }

        val etJamBuka = EditText(context).apply {
            hint = "Jam Buka (08:00)"
            setText(data.jamBuka)
        }

        val etJamTutup = EditText(context).apply {
            hint = "Jam Tutup (17:00)"
            setText(data.jamTutup)
        }

        layout.addView(etNama)
        layout.addView(etDeskripsi)
        layout.addView(etImage)
        layout.addView(etLat)
        layout.addView(etLng)
        layout.addView(etJamBuka)
        layout.addView(etJamTutup)

        AlertDialog.Builder(context)
            .setTitle("Edit Wisata")
            .setView(layout)
            .setPositiveButton("Simpan") { _, _ ->
                val db = AppDatabase.getDatabase(context)

                val updated = Wisata(
                    id = data.id,
                    nama = etNama.text.toString(),
                    deskripsi = etDeskripsi.text.toString(),
                    image = etImage.text.toString(), // Menyimpan path file lokal / URL yang di-edit
                    lat = etLat.text.toString().toDoubleOrNull() ?: 0.0,
                    lng = etLng.text.toString().toDoubleOrNull() ?: 0.0,
                    jamBuka = etJamBuka.text.toString(),
                    jamTutup = etJamTutup.text.toString()
                )

                val result = db.wisataDao().update(updated)

                if (result == 0) {
                    Toast.makeText(context, "Update gagal ❌", Toast.LENGTH_SHORT).show()
                } else {
                    val index = list.indexOf(data)
                    if (index != -1) {
                        list[index] = updated
                    }

                    filter("")
                    Toast.makeText(context, "Data diupdate 🔥", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }
}