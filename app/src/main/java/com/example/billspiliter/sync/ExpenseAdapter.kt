package com.example.billspiliter.sync

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.billspiliter.R
import com.example.billspiliter.data.ExpenseWithMember
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ExpenseAdapter(
    private var expenses: List<ExpenseWithMember>
) : RecyclerView.Adapter<ExpenseAdapter.ExpenseViewHolder>() {

    class ExpenseViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val description: TextView = itemView.findViewById(R.id.textViewDescription)
        val amount: TextView = itemView.findViewById(R.id.textViewAmount)
        val paidBy: TextView = itemView.findViewById(R.id.textViewPaidBy)
        val dateTime: TextView = itemView.findViewById(R.id.textViewDateTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExpenseViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_expense, parent, false)
        return ExpenseViewHolder(view)
    }

    override fun onBindViewHolder(holder: ExpenseViewHolder, position: Int) {
        val expenseWithMember = expenses[position]
        val expense = expenseWithMember.expense

        holder.description.text = expense.description
        holder.amount.text = "₹${"%.2f".format(expense.amount)}"
        holder.paidBy.text = "Paid by: ${expenseWithMember.payerName}"

        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        holder.dateTime.text = sdf.format(Date(expense.timestamp))
    }

    override fun getItemCount(): Int = expenses.size

    fun updateData(newExpenses: List<ExpenseWithMember>) {
        expenses = newExpenses
        notifyDataSetChanged()
    }
}
