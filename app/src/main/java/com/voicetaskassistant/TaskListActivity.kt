package com.voicetaskassistant

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.voicetaskassistant.data.TaskEntity
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class TaskListActivity : AppCompatActivity() {

    private lateinit var adapter: TaskAdapter
    private val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.CHINESE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_task_list)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val tvEmpty = findViewById<TextView>(R.id.tvEmpty)
        adapter = TaskAdapter { task ->
            lifecycleScope.launch {
                App.database.taskDao().deleteTask(task)
            }
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            startActivity(Intent(this, VoiceCommandActivity::class.java))
        }

        lifecycleScope.launch {
            App.database.taskDao().getAllTasks().collectLatest { tasks ->
                adapter.submitList(tasks)
                tvEmpty.visibility = if (tasks.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    inner class TaskAdapter(private val onDelete: (TaskEntity) -> Unit) :
        RecyclerView.Adapter<TaskAdapter.ViewHolder>() {

        private var tasks: List<TaskEntity> = emptyList()

        fun submitList(newTasks: List<TaskEntity>) {
            tasks = newTasks
            notifyDataSetChanged()
        }

        inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val tvContent: TextView = view.findViewById(R.id.tvTaskContent)
            val tvTime: TextView = view.findViewById(R.id.tvTaskTime)
            val tvDelete: TextView = view.findViewById(R.id.tvDelete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_task, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val task = tasks[position]
            holder.tvContent.text = task.content
            holder.tvTime.text = dateFormat.format(Date(task.alarmTimeMillis))
            holder.tvDelete.setOnClickListener { onDelete(task) }
        }

        override fun getItemCount() = tasks.size
    }
}
