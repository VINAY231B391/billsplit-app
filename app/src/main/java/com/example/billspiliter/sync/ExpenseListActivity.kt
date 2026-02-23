package com.example.billspiliter.sync

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.billspiliter.R
import com.example.billspiliter.data.TripApp
import com.example.billspiliter.data.ExpenseWithMember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ExpenseListActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ExpenseAdapter
    private var tripId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_expense_list)

        recyclerView = findViewById(R.id.recyclerViewExpenses)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ExpenseAdapter(emptyList())
        recyclerView.adapter = adapter

        tripId = intent.getIntExtra("trip_id", -1)
        if (tripId == -1) return

        val db = (application as TripApp).database
        val expenseDao = db.expenseDao()

        lifecycleScope.launch {
            expenseDao.getExpensesWithMemberFlow(tripId).collectLatest { expenses ->
                withContext(Dispatchers.Main) {
                    adapter.updateData(expenses)
                }
            }
        }
    }
}
