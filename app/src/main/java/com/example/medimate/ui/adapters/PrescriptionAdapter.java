package com.example.medimate.ui.adapters;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.RecyclerView;
import com.example.medimate.R;
import java.io.File;
import java.util.List;

public class PrescriptionAdapter extends RecyclerView.Adapter<PrescriptionAdapter.ViewHolder> {

    private final List<File> prescriptions;
    private final Context context;

    public PrescriptionAdapter(List<File> prescriptions, Context context) {
        this.prescriptions = prescriptions;
        this.context = context;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_prescription, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        File file = prescriptions.get(position);

        // Load thumbnail safely
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 4; // Downsample to save memory and prevent crashes
        Bitmap bitmap = BitmapFactory.decodeFile(file.getAbsolutePath(), options);

        if (bitmap != null) {
            holder.ivPrescription.setImageBitmap(bitmap);
        } else {
            holder.ivPrescription.setImageResource(R.drawable.ic_prescription); // Fallback icon
        }

        holder.itemView.setOnClickListener(v -> {
            try {
                // Open image using FileProvider
                Uri uri = FileProvider.getUriForFile(context,
                        context.getPackageName() + ".fileprovider", file);

                Intent intent = new Intent(Intent.ACTION_VIEW);
                intent.setDataAndType(uri, "image/*");
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

                context.startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(context, "Cannot open this image", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() {
        return prescriptions.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivPrescription;

        ViewHolder(View itemView) {
            super(itemView);
            ivPrescription = itemView.findViewById(R.id.ivPrescription);
        }
    }
}