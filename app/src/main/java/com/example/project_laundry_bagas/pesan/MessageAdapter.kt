package com.example.project_laundry_bagas.pesan

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import com.bumptech.glide.Glide
import com.example.project_laundry_bagas.R
import com.example.project_laundry_bagas.databinding.ItemMessageBinding
import com.google.android.material.snackbar.Snackbar

class MessageAdapter(
    context: Context,
    private val messages: List<MessageModel>
) : ArrayAdapter<MessageModel>(context, 0, messages) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val binding: ItemMessageBinding
        val view: View

        if (convertView == null) {
            binding = ItemMessageBinding.inflate(LayoutInflater.from(context), parent, false)
            view = binding.root
            view.tag = binding
        } else {
            binding = convertView.tag as ItemMessageBinding
            view = convertView
        }

        val data = getItem(position)
        if (data != null) {
            binding.textSender.text = data.senderName
            binding.textMessage.text = data.messageText

            Glide.with(context)
                .load(data.avatarUrl)
                .placeholder(R.color.kilau_border)
                .error(R.color.kilau_border)
                .into(binding.avatarImg)

            view.setOnClickListener {
                Snackbar.make(parent, "Pesan dari ${data.senderName}: ${data.messageText}", Snackbar.LENGTH_SHORT).show()
            }
        }

        return view
    }
}
