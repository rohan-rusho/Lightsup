package com.rohanrusho.trailvault.ui.journeys;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.rohanrusho.trailvault.R;
import com.rohanrusho.trailvault.data.db.entity.JourneyEntity;
import com.rohanrusho.trailvault.data.model.UnitSystem;
import com.rohanrusho.trailvault.data.repository.JourneyRepository;
import com.rohanrusho.trailvault.databinding.ItemJourneyCardBinding;
import com.rohanrusho.trailvault.util.DateUtils;
import com.rohanrusho.trailvault.util.UnitFormatter;

import java.util.ArrayList;
import java.util.List;

/**
 * Reusable RecyclerView adapter displaying journey cards with offline route thumbnails.
 */
public class JourneyAdapter extends RecyclerView.Adapter<JourneyAdapter.VH> {

    public interface Listener {
        void onJourneyClick(JourneyEntity journey);
        void onToggleFavorite(JourneyEntity journey);
    }

    private final List<JourneyEntity> items = new ArrayList<>();
    private final JourneyRepository repository;
    private final Listener listener;
    private UnitSystem units = UnitSystem.METRIC;

    public JourneyAdapter(JourneyRepository repository, Listener listener) {
        this.repository = repository;
        this.listener = listener;
    }

    public void setUnits(UnitSystem units) {
        this.units = units == null ? UnitSystem.METRIC : units;
        notifyDataSetChanged();
    }

    public void submitList(List<JourneyEntity> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemJourneyCardBinding b = ItemJourneyCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new VH(b);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        JourneyEntity j = items.get(position);
        holder.binding.tvItemType.setText(j.type.getDisplayName().toUpperCase());
        holder.binding.tvItemTitle.setText(j.name);
        holder.binding.tvItemDate.setText(DateUtils.formatDateTime(j.startTimeMs));
        holder.binding.tvItemDistance.setText(UnitFormatter.formatDistance(j.totalDistanceM, units));
        holder.binding.tvItemDuration.setText(UnitFormatter.formatDurationHuman(j.totalDurationMs));
        holder.binding.tvItemSpeed.setText(UnitFormatter.formatSpeed(j.avgSpeedMs, units));
        holder.binding.btnItemFav.setImageResource(j.isFavorite ? R.drawable.ic_star : R.drawable.ic_star_outline);

        holder.binding.thumbRoute.setTag(j.id);
        holder.binding.thumbRoute.setPoints(null);
        repository.getJourneyPreviewPointsAsync(j.id, pts -> {
            if (j.id.equals(holder.binding.thumbRoute.getTag())) {
                holder.binding.thumbRoute.setPoints(pts);
            }
        });

        holder.binding.getRoot().setOnClickListener(v -> listener.onJourneyClick(j));
        holder.binding.btnItemFav.setOnClickListener(v -> listener.onToggleFavorite(j));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemJourneyCardBinding binding;
        VH(ItemJourneyCardBinding b) {
            super(b.getRoot());
            this.binding = b;
        }
    }
}
