package com.vyshnavi.yolov3detection

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vyshnavi.yolov3detection.db.AppDatabase
import com.vyshnavi.yolov3detection.db.Person
import java.io.File

class PersonAdapter(
    private val db: AppDatabase,
    private val onDelete: (Person) -> Unit
) : ListAdapter<Person, PersonAdapter.Holder>(object : DiffUtil.ItemCallback<Person>() {
    override fun areItemsTheSame(a: Person, b: Person) = a.id == b.id
    override fun areContentsTheSame(a: Person, b: Person) = a == b
}) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_person, parent, false)
        return Holder(v)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.bind(getItem(position), onDelete)
    }

    class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val ivPhoto: ImageView = itemView.findViewById(R.id.ivPhoto)
        private val tvName: TextView = itemView.findViewById(R.id.tvName)

        fun bind(person: Person, onDelete: (Person) -> Unit) {
            tvName.text = person.name
            person.photoPath?.let { path ->
                if (File(path).exists()) {
                    val bm = BitmapFactory.decodeFile(path)
                    ivPhoto.setImageBitmap(bm)
                } else {
                    ivPhoto.setImageDrawable(null)
                }
            } ?: run { ivPhoto.setImageDrawable(null) }
            itemView.setOnLongClickListener {
                onDelete(person)
                true
            }
        }
    }
}
