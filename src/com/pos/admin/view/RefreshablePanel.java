package com.pos.admin.view;

/**
 * Kontrak antarmuka panel di dalam Admin Back-Office agar dapat me-refresh data secara sinkron.
 */
public interface RefreshablePanel {
    void refreshData();
}
