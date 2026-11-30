package com.um.carishade.ui;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.um.carishade.R;
import com.um.carishade.data.HazardDatabaseHelper;
import com.um.carishade.model.HeatHazardReport;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class HazardFeedAdapter extends RecyclerView.Adapter<HazardFeedAdapter.ViewHolder> {

    private final Context context;
    private final List<HeatHazardReport> reports;
    private final HazardDatabaseHelper dbHelper;

    public HazardFeedAdapter(Context context, List<HeatHazardReport> reports, HazardDatabaseHelper dbHelper) {
        this.context = context;
        this.reports = reports;
        this.dbHelper = dbHelper;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_hazard_report, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        HeatHazardReport report = reports.get(position);

        holder.tvCategory.setText(report.getCategory());
        holder.tvTitle.setText(report.getTitle());
        holder.tvLocation.setText(String.format(Locale.getDefault(),
                "%s (%.4f, %.4f)", report.getLocationName(), report.getLatitude(), report.getLongitude()));
        holder.tvDesc.setText(report.getDescription().isEmpty() ? "No additional notes." : report.getDescription());
        holder.tvTime.setText(report.getTimestamp());

        styleStatusBadge(holder.tvStatus, report.getStatus());

        holder.tvStatus.setOnClickListener(v -> {
            String nextStatus;
            switch (report.getStatus()) {
                case "Reported":
                    nextStatus = "In Progress";
                    break;
                case "In Progress":
                    nextStatus = "Resolved";
                    break;
                default:
                    nextStatus = "Reported";
                    break;
            }
            report.setStatus(nextStatus);
            dbHelper.updateReportStatus(report.getId(), nextStatus);
            styleStatusBadge(holder.tvStatus, nextStatus);
        });

        if (report.getImagePath() != null && !report.getImagePath().isEmpty()) {
            File imgFile = new File(report.getImagePath());
            if (imgFile.exists()) {
                holder.ivPhoto.setVisibility(View.VISIBLE);
                holder.ivPhoto.setImageURI(Uri.fromFile(imgFile));
            } else {
                holder.ivPhoto.setVisibility(View.GONE);
            }
        } else {
            holder.ivPhoto.setVisibility(View.GONE);
        }
    }

    private void styleStatusBadge(TextView badge, String status) {
        badge.setText(status);
        if ("Resolved".equals(status)) {
            badge.setBackgroundColor(ContextCompat.getColor(context, R.color.status_resolved_bg));
            badge.setTextColor(ContextCompat.getColor(context, R.color.status_resolved_text));
        } else if ("In Progress".equals(status)) {
            badge.setBackgroundColor(ContextCompat.getColor(context, R.color.status_progress_bg));
            badge.setTextColor(ContextCompat.getColor(context, R.color.status_progress_text));
        } else {
            badge.setBackgroundColor(ContextCompat.getColor(context, R.color.status_reported_bg));
            badge.setTextColor(ContextCompat.getColor(context, R.color.status_reported_text));
        }
    }

    @Override
    public int getItemCount() {
        return reports.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory, tvStatus, tvTitle, tvLocation, tvDesc, tvTime;
        ImageView ivPhoto;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tvItemCategory);
            tvStatus = itemView.findViewById(R.id.tvItemStatus);
            tvTitle = itemView.findViewById(R.id.tvItemTitle);
            tvLocation = itemView.findViewById(R.id.tvItemLocation);
            tvDesc = itemView.findViewById(R.id.tvItemDesc);
            tvTime = itemView.findViewById(R.id.tvItemTime);
            ivPhoto = itemView.findViewById(R.id.ivItemPhoto);
        }
    }
}