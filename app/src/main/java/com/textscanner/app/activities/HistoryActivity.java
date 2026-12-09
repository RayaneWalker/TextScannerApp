package com.textscanner.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.SearchView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.textscanner.app.R;
import com.textscanner.app.adapters.HistoryAdapter;
import com.textscanner.app.database.ScanEntity;
import com.textscanner.app.database.ScanRepository;
import com.textscanner.app.databinding.ActivityHistoryBinding;

import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private ActivityHistoryBinding binding;
    private ScanRepository repository;
    private HistoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Scan History");
        }

        repository = new ScanRepository(this);
        setupRecyclerView();
        observeHistory();
    }

    private void setupRecyclerView() {
        adapter = new HistoryAdapter(this, scan -> {
            Intent intent = new Intent(this, DetailActivity.class);
            intent.putExtra(DetailActivity.EXTRA_SCAN_ID, scan.getId());
            startActivity(intent);
        });

        adapter.setOnItemLongClickListener(scan -> showDeleteDialog(scan));

        binding.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        binding.rvHistory.setAdapter(adapter);
    }

    private void observeHistory() {
        repository.getAllScans().observe(this, scans -> {
            if (scans != null && !scans.isEmpty()) {
                adapter.submitList(scans);
                binding.tvEmptyHistory.setVisibility(View.GONE);
                binding.rvHistory.setVisibility(View.VISIBLE);
                binding.tvCount.setText(scans.size() + " scan" + (scans.size() == 1 ? "" : "s"));
            } else {
                binding.tvEmptyHistory.setVisibility(View.VISIBLE);
                binding.rvHistory.setVisibility(View.GONE);
                binding.tvCount.setText("0 scans");
            }
        });
    }

    private void showDeleteDialog(ScanEntity scan) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Scan")
                .setMessage("Remove this scan from history?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    repository.delete(scan);
                    Toast.makeText(this, "Scan deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showClearAllDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Clear All History")
                .setMessage("Are you sure you want to delete all scan history? This cannot be undone.")
                .setPositiveButton("Clear All", (dialog, which) -> {
                    repository.deleteAll();
                    Toast.makeText(this, "All history cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performSearch(String query) {
        if (query == null || query.trim().isEmpty()) {
            observeHistory(); // Reset to show all
            return;
        }

        repository.searchScans(query.trim(), results -> {
            runOnUiThread(() -> {
                if (results != null && !results.isEmpty()) {
                    adapter.submitList(results);
                    binding.tvEmptyHistory.setVisibility(View.GONE);
                    binding.rvHistory.setVisibility(View.VISIBLE);
                    binding.tvCount.setText(results.size() + " result" + (results.size() == 1 ? "" : "s"));
                } else {
                    adapter.submitList(null);
                    binding.tvEmptyHistory.setText("No results for \"" + query + "\"");
                    binding.tvEmptyHistory.setVisibility(View.VISIBLE);
                    binding.rvHistory.setVisibility(View.GONE);
                    binding.tvCount.setText("0 results");
                }
            });
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.history_menu, menu);

        MenuItem searchItem = menu.findItem(R.id.action_search);
        SearchView searchView = (SearchView) searchItem.getActionView();
        searchView.setQueryHint("Search extracted text...");
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.isEmpty()) {
                    observeHistory();
                } else {
                    performSearch(newText);
                }
                return true;
            }
        });

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            onBackPressed();
            return true;
        } else if (item.getItemId() == R.id.action_clear_all) {
            showClearAllDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
