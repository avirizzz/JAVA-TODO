import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Simple modern-looking To-Do list using Swing.
 * Features:
 * - Add tasks
 * - Delete selected tasks
 * - Edit on double-click
 * - Priorities (Low, Medium, High)
 * - Filter by priority / search
 * - Persistence to tasks.txt in app folder
 * - Keyboard shortcuts: Enter to add, Delete to remove, Ctrl+S to save
 */
public class TodoListApp extends JFrame {
    private DefaultListModel<Task> listModel = new DefaultListModel<>();
    private JList<Task> taskList;
    private JTextField inputField;
    private JComboBox<String> priorityBox;
    private JTextField searchField;
    private final Path saveFile;

    public static void main(String[] args) {
        // Use Nimbus if available for a modern look
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (Exception ignored) {
        }

        SwingUtilities.invokeLater(() -> {
            TodoListApp app = new TodoListApp();
            app.setVisible(true);
        });
    }

    public TodoListApp() {
        super("To-Do — Modern Swing");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 500);
        setLocationRelativeTo(null);
        saveFile = Path.of(System.getProperty("user.dir"), "tasks.txt");
        initUI();
        loadTasks();
    }

    private void initUI() {
    JPanel root = new JPanel(new BorderLayout(12, 12));
    root.setBorder(new EmptyBorder(14, 14, 14, 14));
    root.setBackground(new Color(0xF6F8FB));

        // Top: add controls
    JPanel top = new JPanel(new BorderLayout(8, 8));
    top.setOpaque(false);

    inputField = new JTextField();
    inputField.setFont(inputField.getFont().deriveFont(15f));
    inputField.setToolTipText("Type a task and press Enter or click Add");
    inputField.setBorder(new LineBorder(new Color(0xE6EAF0), 1, true));
    inputField.setBackground(Color.WHITE);

    priorityBox = new JComboBox<>(new String[]{"Medium", "High", "Low"});

    JButton addBtn = new JButton("Add");
    addBtn.setToolTipText("Add task (Enter)");
    stylePrimaryButton(addBtn);

        JPanel addPanel = new JPanel(new BorderLayout(6, 6));
        addPanel.add(inputField, BorderLayout.CENTER);
        addPanel.add(priorityBox, BorderLayout.EAST);

        top.add(addPanel, BorderLayout.CENTER);
        top.add(addBtn, BorderLayout.EAST);

        // Middle: list
    listModel = new DefaultListModel<>();
    taskList = new JList<>(listModel);
        taskList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    taskList.setCellRenderer(new TaskCellRenderer());
    taskList.setFont(taskList.getFont().deriveFont(13f));
    taskList.setBackground(new Color(0xFFFFFF));

        JScrollPane scroll = new JScrollPane(taskList);

        // Right: controls
    JPanel right = new JPanel();
    right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
    right.setBorder(new EmptyBorder(0, 8, 0, 0));
    right.setOpaque(false);

    JButton deleteBtn = new JButton("Delete Selected");
    deleteBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
    styleSecondaryButton(deleteBtn);

    JButton saveBtn = new JButton("Save");
    saveBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
    styleSecondaryButton(saveBtn);

    JButton copyBtn = new JButton("Copy Task");
    copyBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
    styleSecondaryButton(copyBtn);

    searchField = new JTextField();
    searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
    searchField.setToolTipText("Filter tasks by text");
    searchField.setBorder(new LineBorder(new Color(0xE6EAF0), 1, true));
    searchField.setBackground(Color.WHITE);
    searchField.setFont(searchField.getFont().deriveFont(13f));
    addPlaceholder(searchField, "Search tasks...");

    JComboBox<String> filterBox = new JComboBox<>(new String[]{"All", "High", "Medium", "Low"});
        filterBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));

    right.add(Box.createVerticalStrut(4));
    JLabel searchLabel = new JLabel("Search");
    searchLabel.setForeground(new Color(0x6B7280));
    right.add(searchLabel);
    right.add(searchField);
        right.add(Box.createVerticalStrut(8));
        right.add(new JLabel("Filter by priority"));
        right.add(filterBox);
        right.add(Box.createVerticalStrut(16));
        right.add(deleteBtn);
        right.add(Box.createVerticalStrut(6));
        right.add(saveBtn);
        right.add(Box.createVerticalStrut(6));
        right.add(copyBtn);
        right.add(Box.createVerticalGlue());

    // card-like center panel
    JPanel centerCard = new JPanel(new BorderLayout());
    centerCard.setBorder(new EmptyBorder(8, 8, 8, 8));
    centerCard.setBackground(Color.WHITE);
    centerCard.add(scroll, BorderLayout.CENTER);

    root.add(top, BorderLayout.NORTH);
    root.add(centerCard, BorderLayout.CENTER);
    root.add(right, BorderLayout.EAST);

        setContentPane(root);

        // Actions
        addBtn.addActionListener(e -> addTaskFromInput());
        inputField.addActionListener(e -> addTaskFromInput());

        deleteBtn.addActionListener(e -> deleteSelected());
        saveBtn.addActionListener(e -> saveTasks());
        copyBtn.addActionListener(e -> copySelectedToClipboard());

        // Enter to add, Delete key to remove
        taskList.addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE) deleteSelected();
            }
        });

        // Double-click to edit
        taskList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int idx = taskList.locationToIndex(e.getPoint());
                    if (idx >= 0) editTask(idx);
                }
            }
        });

        // Search/filter
        ActionListener refreshFilter = e -> refreshFilteredList(filterBox.getSelectedItem().toString(), searchField.getText());
        filterBox.addActionListener(refreshFilter);
        searchField.addActionListener(refreshFilter);
        searchField.getDocument().addDocumentListener(new SimpleDocumentListener() {
            @Override
            public void changed() { refreshAllFilters(); }
        });

        // Shortcuts
        KeyStroke saveKs = KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK);
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(saveKs, "save");
        root.getActionMap().put("save", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                saveTasks();
            }
        });
    }

    private void addTaskFromInput() {
        String text = inputField.getText().trim();
        if (text.isEmpty()) return;
        String pr = (String) priorityBox.getSelectedItem();
        Priority p = Priority.MEDIUM;
        if (pr != null) {
            if (pr.startsWith("High")) p = Priority.HIGH;
            else if (pr.startsWith("Low")) p = Priority.LOW;
            else p = Priority.MEDIUM;
        }
        Task t = new Task(text, p, LocalDateTime.now());
        listModel.addElement(t);
        inputField.setText("");
        inputField.requestFocusInWindow();
    }

    private void deleteSelected() {
        int idx = taskList.getSelectedIndex();
        if (idx >= 0) listModel.remove(idx);
    }

    private void editTask(int idx) {
        Task t = listModel.get(idx);
        String newText = JOptionPane.showInputDialog(this, "Edit task:", t.text);
        if (newText != null) {
            t.text = newText.trim();
            listModel.set(idx, t);
        }
    }

    private void copySelectedToClipboard() {
        Task t = taskList.getSelectedValue();
        if (t != null) {
            StringSelection sel = new StringSelection(t.toSaveString());
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(sel, null);
        }
    }

    private void refreshAllFilters() {
        String filter = searchField.getText();
        JComboBox<?> cb = null;
        // find the filter box in UI hierarchy (hacky but fine here)
        for (Component c : ((JPanel) getContentPane()).getComponents()) {
            if (c instanceof JPanel) {
                for (Component inner : ((JPanel) c).getComponents()) {
                    if (inner instanceof JComboBox) cb = (JComboBox<?>) inner;
                }
            }
        }
        String sel = cb == null ? "All" : (String) cb.getSelectedItem();
        refreshFilteredList(sel, filter);
    }

    private void refreshFilteredList(String priorityFilter, String textFilter) {
        List<Task> all = listModel.elements().asIterator().hasNext()
                ? new ArrayList<>() : new ArrayList<>();
        // copy to temp list
        for (int i = 0; i < listModel.size(); i++) all.add(listModel.get(i));

        List<Task> filtered = all.stream().filter(t -> {
            boolean ok = true;
            if (priorityFilter != null && !priorityFilter.equals("All")) {
                if (priorityFilter.startsWith("High")) ok &= t.priority == Priority.HIGH;
                else if (priorityFilter.startsWith("Medium")) ok &= t.priority == Priority.MEDIUM;
                else if (priorityFilter.startsWith("Low")) ok &= t.priority == Priority.LOW;
            }
            if (textFilter != null && !textFilter.isEmpty()) {
                ok &= t.text.toLowerCase().contains(textFilter.toLowerCase());
            }
            return ok;
        }).collect(Collectors.toList());

        // update listModel view (replace model contents)
        listModel.clear();
        for (Task t : filtered) listModel.addElement(t);
    }

    // UI helpers
    private void stylePrimaryButton(JButton b) {
        b.setBackground(new Color(0x2563EB));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(8, 14, 8, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void styleSecondaryButton(JButton b) {
        b.setBackground(new Color(0xF3F4F6));
        b.setForeground(new Color(0x111827));
        b.setFocusPainted(false);
        b.setBorder(new LineBorder(new Color(0xE6EAF0), 1, true));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void addPlaceholder(JTextField tf, String placeholder) {
        tf.putClientProperty("JTextField.placeholderText", placeholder);
        // simple focus-based placeholder simulation
        tf.addFocusListener(new FocusAdapter() {
            String old = null;
            @Override
            public void focusGained(FocusEvent e) {
                if (tf.getText().equals(placeholder)) tf.setText("");
            }
            @Override
            public void focusLost(FocusEvent e) {
                if (tf.getText().isEmpty()) tf.setText(placeholder);
            }
        });
        tf.setText(placeholder);
        tf.setForeground(new Color(0x6B7280));
        tf.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (tf.getText().equals(placeholder)) tf.setText("");
            }
        });
    }

    private void saveTasks() {
        try {
            List<String> lines = new ArrayList<>();
            for (int i = 0; i < listModel.size(); i++) lines.add(listModel.get(i).toSaveString());
            Files.write(saveFile, lines, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            JOptionPane.showMessageDialog(this, "Saved to " + saveFile.toString());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to save: " + ex.getMessage());
        }
    }

    private void loadTasks() {
        if (!Files.exists(saveFile)) return;
        try {
            List<String> lines = Files.readAllLines(saveFile);
            listModel.clear();
            for (String l : lines) {
                Task t = Task.fromSaveString(l);
                if (t != null) listModel.addElement(t);
            }
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to load tasks: " + ex.getMessage());
        }
    }

    // Simple task model
    static class Task {
        String text;
        Priority priority;
        LocalDateTime created;

        Task(String text, Priority priority, LocalDateTime created) {
            this.text = text;
            this.priority = priority;
            this.created = created;
        }

        String toSaveString() {
            return priority.name() + "|" + created.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME) + "|" + text.replace("\n", " ");
        }

        static Task fromSaveString(String s) {
            try {
                String[] parts = s.split("\\|", 3);
                Priority p = Priority.valueOf(parts[0]);
                LocalDateTime dt = LocalDateTime.parse(parts[1], DateTimeFormatter.ISO_LOCAL_DATE_TIME);
                return new Task(parts[2], p, dt);
            } catch (Exception e) {
                return null;
            }
        }

        @Override
        public String toString() {
            return text;
        }
    }

    enum Priority {LOW, MEDIUM, HIGH}

    // Renderer to make items look nicer
    static class TaskCellRenderer extends JPanel implements ListCellRenderer<Task> {
        private JLabel title = new JLabel();
        private JLabel meta = new JLabel();

        TaskCellRenderer() {
            setLayout(new BorderLayout(6, 6));
            title.setFont(title.getFont().deriveFont(Font.BOLD, 13f));
            meta.setFont(meta.getFont().deriveFont(Font.PLAIN, 11f));
            meta.setForeground(Color.DARK_GRAY);
            add(title, BorderLayout.CENTER);
            add(meta, BorderLayout.EAST);
            setBorder(new EmptyBorder(6, 6, 6, 6));
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Task> list, Task value, int index, boolean isSelected, boolean cellHasFocus) {
            title.setText(value.text);
            String sym = value.priority == Priority.HIGH ? "[H]" : value.priority == Priority.LOW ? "[L]" : "[M]";
            meta.setText(sym);
            setBackground(isSelected ? new Color(0xDCEFFD) : Color.WHITE);
            setOpaque(true);
            return this;
        }
    }

    // tiny document listener helper
    interface SimpleDocumentListener extends javax.swing.event.DocumentListener {
        void changed();

        @Override
        default void insertUpdate(javax.swing.event.DocumentEvent e) { changed(); }

        @Override
        default void removeUpdate(javax.swing.event.DocumentEvent e) { changed(); }

        @Override
        default void changedUpdate(javax.swing.event.DocumentEvent e) { changed(); }
    }
}
