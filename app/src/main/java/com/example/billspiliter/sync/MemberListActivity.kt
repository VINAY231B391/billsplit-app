package com.example.billspiliter

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.billspiliter.data.Member
import com.example.billspiliter.data.TripApp
import com.example.billspiliter.databinding.ActivityMemberListBinding
import kotlinx.coroutines.launch

class MemberListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMemberListBinding
    private var tripId: Int = -1
    private lateinit var memberAdapter: MemberAdapter
    private var members: List<Member> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMemberListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tripId = intent.getIntExtra("trip_id", -1)
        if (tripId == -1) {
            Toast.makeText(this, "Trip ID missing", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val db = (application as TripApp).database
        val memberDao = db.memberDao()

        binding.recyclerViewMembers.layoutManager = LinearLayoutManager(this)

        lifecycleScope.launch {
            members = memberDao.getMembersForTripDirect(tripId)
            memberAdapter = MemberAdapter(members) { member ->
                val intent = Intent(this@MemberListActivity, AddExpenseActivity::class.java)
                intent.putExtra("trip_id", tripId)
                intent.putExtra("member_id", member.memberId) // Optional, for preselection
                startActivity(intent)
            }
            binding.recyclerViewMembers.adapter = memberAdapter
        }

        binding.buttonViewSplit.setOnClickListener {
            val intent = Intent(this, SplitSummaryActivity::class.java)
            intent.putExtra("trip_id", tripId)
            startActivity(intent)
        }
    }
}
