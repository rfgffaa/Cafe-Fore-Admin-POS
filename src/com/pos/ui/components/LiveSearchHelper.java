package com.pos.ui.components;

import java.util.regex.Pattern;
import javax.swing.JTextField;
import javax.swing.RowFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/**
 * Utilitas Real-Time Instant Search berbasis DocumentListener + TableRowSorter.
 * Mendukung pencarian case-insensitive dan partial match sejak huruf pertama diketik,
 * serta aman dari karakter regex khusus (Pattern.quote).
 */
public final class LiveSearchHelper {

    private LiveSearchHelper() {
    }

    /**
     * Memasang DocumentListener pada JTextField untuk memicu callback setiap kali teks berubah.
     */
    public static void attachDocumentListener(JTextField field, Runnable onTextChanged) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onTextChanged.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onTextChanged.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onTextChanged.run();
            }
        });
    }

    /**
     * Membuat RowFilter regex case-insensitive + partial match yang aman terhadap karakter khusus.
     */
    public static <M extends TableModel> RowFilter<M, Object> createContainsFilter(String rawQuery, int... columns) {
        if (rawQuery == null || rawQuery.trim().isEmpty()) {
            return null;
        }
        String regex = "(?i)" + Pattern.quote(rawQuery.trim());
        if (columns != null && columns.length > 0) {
            return RowFilter.regexFilter(regex, columns);
        }
        return RowFilter.regexFilter(regex);
    }

    /**
     * Memasang instant live search langsung ke TableRowSorter pada kolom tertentu.
     */
    public static <M extends TableModel> void bindInstantTableSearch(
            JTextField searchField,
            TableRowSorter<M> sorter,
            Runnable afterFilter,
            int... searchableColumns) {
        attachDocumentListener(searchField, () -> {
            RowFilter<M, Object> filter = createContainsFilter(searchField.getText(), searchableColumns);
            sorter.setRowFilter(filter);
            if (afterFilter != null) {
                afterFilter.run();
            }
        });
    }
}
