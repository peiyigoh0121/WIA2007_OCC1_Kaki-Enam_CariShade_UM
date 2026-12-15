package com.um.carishade.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NavUtils;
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

        View backBtn = findViewById(R.id.backButton);
        if (backBtn != null) {
            backBtn.setOnClickListener(v -> NavUtils.navigateUpFromSameTask(this));
        }

        AppNavHelper.enableUpButton(this);
        AppNavHelper.attachBottomNav(this, AppNavHelper.TAB_HAZARDS);

        dbHelper = new HazardDatabaseHelper(this);
        rvHazardFeed = findViewById(R.id.rvHazardFeed);
        rvHazardFeed.setLayoutManager(new LinearLayoutManager(this));

        Button btnNewReport = findViewById(R.id.btnNewReport);
        btnNewReport.setOnClickListener(v -> {
            startActivity(new Intent(this, ReportHazardActivity.class));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        AppNavHelper.attachBottomNav(this, AppNavHelper.TAB_HAZARDS);
        List<HeatHazardReport> reportList = dbHelper.getAllHazardReports();
        HazardFeedAdapter adapter = new HazardFeedAdapter(this, reportList, dbHelper);
        rvHazardFeed.setAdapter(adapter);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (AppNavHelper.handleUpSelected(this, item.getItemId())) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
