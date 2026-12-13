package com.um.carishade.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.um.carishade.R;
import com.um.carishade.data.HazardDatabaseHelper;
import com.um.carishade.model.HeatHazardReport;

import java.util.List;

public class HazardFeedActivity extends AppCompatActivity {

    private RecyclerView rvHazardFeed;
    private HazardDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hazard_feed);

        dbHelper = new HazardDatabaseHelper(this);
        rvHazardFeed = findViewById(R.id.rvHazardFeed);
        rvHazardFeed.setLayoutManager(new LinearLayoutManager(this));

        Button btnNewReport = findViewById(R.id.btnNewReport);
        btnNewReport.setOnClickListener(v -> {
            startActivity(new Intent(this, ReportHazardActivity.class));
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        List<HeatHazardReport> reportList = dbHelper.getAllHazardReports();
        HazardFeedAdapter adapter = new HazardFeedAdapter(this, reportList, dbHelper);
        rvHazardFeed.setAdapter(adapter);
    }
}