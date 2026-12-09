package com.textscanner.app.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.textscanner.app.R;
import com.textscanner.app.database.ScanEntity;
import com.textscanner.app.utils.ImageUtils;

import java.io.File;

public class HistoryAdapter extends ListAdapter<ScanEntity, HistoryAdapter.ScanViewHolder> {

    private final Context context;
    private final OnItemClickListener clickListener;
    private OnItemLongClickListener longClickListener;

    private static final DiffUtil.ItemCallback<ScanEntity> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<ScanEntity>() {
                @Override
                public boolean areItemsTheSame(@NonNull ScanEntity oldItem, @NonNull ScanEntity newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull ScanEntity oldItem, @NonNull ScanEntity newItem) {
                    return oldItem.getTimestamp() == newItem.getTimestamp()
                            && oldItem.getExtractedText().equals(newItem.getExtractedText());
                }
            };

    public HistoryAdapter(Context context, OnItemClickListener clickListener) {
        super(DIFF_CALLBACK);
        this.context = context;
        this.clickListener = clickListener;
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.longClickListener = listener;
    }

    @NonNull
    @Override
    public ScanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_history, parent, false);
        return new ScanViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ScanViewHolder holder, int position) {
        ScanEntity scan = getItem(position);
        holder.bind(scan);
    }

    class ScanViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivThumbnail;
        private final TextView tvTextPreview;
        private final TextView tvDateTime;
        private final TextView tvScanBadge;
        private final View scanModeIndicator;

        public ScanViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumbnail = itemView.findViewById(R.id.iv_thumbnail);
            tvTextPreview = itemView.findViewById(R.id.tv_text_preview);
            tvDateTime = itemView.findViewById(R.id.tv_date_time);
            tvScanBadge = itemView.findViewById(R.id.tv_scan_badge);
            scanModeIndicator = itemView.findViewById(R.id.scan_mode_indicator);
        }

        public void bind(ScanEntity scan) {
            // Load image thumbnail
            File imageFile = new File(scan.getImagePath());
            if (imageFile.exists()) {
                Glide.with(context)
                        .load(imageFile)
                        .placeholder(R.drawable.ic_image_placeholder)
                        .centerCrop()
                        .into(ivThumbnail);
            } else {
                ivThumbnail.setImageResource(R.drawable.ic_image_placeholder);
            }

            // Display text preview
            String text = scan.getExtractedText();
            if (text != null && !text.isEmpty() && !text.equals("No text extracted")) {
                tvTextPreview.setText(text);
            } else {
                tvTextPreview.setText(context.getString(R.string.no_text_extracted));
            }

            // Date/time
            tvDateTime.setText(ImageUtils.formatTimestamp(scan.getTimestamp()));

            // Scan mode badge
            if (scan.isScanMode()) {
                tvScanBadge.setVisibility(View.VISIBLE);
                if (scanModeIndicator != null) scanModeIndicator.setVisibility(View.VISIBLE);
            } else {
                tvScanBadge.setVisibility(View.GONE);
                if (scanModeIndicator != null) scanModeIndicator.setVisibility(View.GONE);
            }

            // Click listeners
            itemView.setOnClickListener(v -> {
                if (clickListener != null) clickListener.onItemClick(scan);
            });

            itemView.setOnLongClickListener(v -> {
                if (longClickListener != null) {
                    longClickListener.onItemLongClick(scan);
                    return true;
                }
                return false;
            });
        }
    }

    public interface OnItemClickListener {
        void onItemClick(ScanEntity scan);
    }

    public interface OnItemLongClickListener {
        void onItemLongClick(ScanEntity scan);
    }
}
