import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;
import com.opencsv.CSVWriter;
import com.opencsv.CSVReader;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.data.category.DefaultCategoryDataset;

public class ModernExpenseTracker extends JFrame {
    private DefaultTableModel model;
    private JTable table;
    private JTextField dateField, amountField, budgetField, startDateField, endDateField;
    private JComboBox<String> categoryBox;
    private double budget = 0;

    public ModernExpenseTracker() {
        setTitle("TRACK EX");
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        BackgroundPanel bgPanel = new BackgroundPanel("background.jpg");
        setContentPane(bgPanel);
        bgPanel.setLayout(new BorderLayout());

        // HEADER
        JLabel title = new JLabel("TRACK EX", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 36));
        title.setForeground(Color.BLACK);
        bgPanel.add(title, BorderLayout.NORTH);

        // MAIN PANEL
        JPanel mainPanel = new JPanel(new BorderLayout());
        mainPanel.setOpaque(false);
        mainPanel.setBorder(new EmptyBorder(30, 300, 30, 300));

        // FORM PANEL
        JPanel formPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        formPanel.setOpaque(false);

        dateField = new JTextField();
        amountField = new JTextField();
        budgetField = new JTextField();

        String[] categories = {"Food", "Transport", "Utilities", "Health", "Entertainment", "Shopping", "Other"};
        categoryBox = new JComboBox<>(categories);
        categoryBox.setEditable(true); // Allow custom input

        formPanel.add(labeledField("Date (YYYY-MM-DD):", dateField));
        formPanel.add(labeledField("Category:", categoryBox));
        formPanel.add(labeledField("Amount:", amountField));
        formPanel.add(labeledField("Budget:", budgetField));

        JButton addButton = new JButton("➕ Add");
        JButton setBudgetButton = new JButton("💰 Set Budget");
        JButton deleteButton = new JButton("🗑️ Delete Selected");
        JButton showAllButton = new JButton("📋 Show All Expenses");

        styleButton(addButton, new Color(46, 204, 113));
        styleButton(setBudgetButton, new Color(52, 152, 219));
        styleButton(deleteButton, new Color(231, 76, 60));
        styleButton(showAllButton, new Color(241, 196, 15));

        JPanel buttonPanel = new JPanel(new GridLayout(2, 2, 10, 10));
        buttonPanel.setOpaque(false);
        buttonPanel.add(addButton);
        buttonPanel.add(setBudgetButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(showAllButton);

        formPanel.add(buttonPanel);
        mainPanel.add(formPanel, BorderLayout.NORTH);

        // TABLE
        model = new DefaultTableModel(new String[]{"Date", "Category", "Amount"}, 0);
        table = new JTable(model);
        JScrollPane tableScroll = new JScrollPane(table);
        mainPanel.add(tableScroll, BorderLayout.CENTER);

        // BOTTOM FILTER PANEL
        JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(new FlowLayout());
        bottomPanel.setOpaque(false);

        startDateField = new JTextField(10);
        endDateField = new JTextField(10);
        JButton filterButton = new JButton("📅 Filter by Date");
        JButton showChartButton = new JButton("📊 Show Chart");
        styleButton(filterButton, Color.ORANGE);
        styleButton(showChartButton, new Color(155, 89, 182));

        JLabel startLabel = new JLabel("Start Date:");
        JLabel endLabel = new JLabel("End Date:");
        startLabel.setForeground(Color.BLACK);
        endLabel.setForeground(Color.BLACK);

        bottomPanel.add(startLabel);
        bottomPanel.add(startDateField);
        bottomPanel.add(endLabel);
        bottomPanel.add(endDateField);
        bottomPanel.add(filterButton);
        bottomPanel.add(showChartButton);

        mainPanel.add(bottomPanel, BorderLayout.SOUTH);
        bgPanel.add(mainPanel, BorderLayout.CENTER);

        // ACTIONS
        addButton.addActionListener(e -> {
            String date = dateField.getText().trim();
            String category = categoryBox.getSelectedItem().toString().trim();
            String amountStr = amountField.getText().trim();

            if (!date.isEmpty() && !category.isEmpty() && !amountStr.isEmpty()) {
                try {
                    double amount = Double.parseDouble(amountStr);
                    model.addRow(new String[]{date, category, String.valueOf(amount)});
                    saveCSV(date, category, String.valueOf(amount));

                    // Check budget
                    double totalSpent = calculateTotalExpense();
                    if (budget > 0 && totalSpent > budget) {
                        JOptionPane.showMessageDialog(this,
                                "⚠️ Budget Exceeded! Total Spent: Rs. " + totalSpent,
                                "Budget Alert", JOptionPane.WARNING_MESSAGE);
                    }

                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(this, "Please enter a valid number for amount.");
                }
            }
        });

        setBudgetButton.addActionListener(e -> {
            try {
                budget = Double.parseDouble(budgetField.getText().trim());
                JOptionPane.showMessageDialog(this, "✅ Budget set: Rs. " + budget);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid amount");
            }
        });

        deleteButton.addActionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow != -1) {
                model.removeRow(selectedRow);
                saveAllToCSV();
            }
        });

        showAllButton.addActionListener(e -> {
            model.setRowCount(0);
            loadCSV();
        });

        filterButton.addActionListener(e -> filterByDate());
        showChartButton.addActionListener(e -> showChart());

        loadCSV();
    }

    private double calculateTotalExpense() {
        double total = 0;
        for (int i = 0; i < model.getRowCount(); i++) {
            try {
                total += Double.parseDouble(model.getValueAt(i, 2).toString());
            } catch (NumberFormatException e) {
                // skip invalid entries
            }
        }
        return total;
    }

    private void saveCSV(String date, String category, String amount) {
        try (CSVWriter writer = new CSVWriter(new FileWriter("expenses.csv", true))) {
            writer.writeNext(new String[]{date, category, amount});
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void saveAllToCSV() {
        try (CSVWriter writer = new CSVWriter(new FileWriter("expenses.csv"))) {
            for (int i = 0; i < model.getRowCount(); i++) {
                String[] row = new String[3];
                for (int j = 0; j < 3; j++) {
                    row[j] = model.getValueAt(i, j).toString();
                }
                writer.writeNext(row);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadCSV() {
        try (CSVReader reader = new CSVReader(new FileReader("expenses.csv"))) {
            String[] nextLine;
            while ((nextLine = reader.readNext()) != null) {
                model.addRow(nextLine);
            }
        } catch (Exception e) {
            System.out.println("CSV not found.");
        }
    }

    private void filterByDate() {
        String start = startDateField.getText().trim();
        String end = endDateField.getText().trim();
        DefaultTableModel filtered = new DefaultTableModel(new String[]{"Date", "Category", "Amount"}, 0);

        for (int i = 0; i < model.getRowCount(); i++) {
            String date = model.getValueAt(i, 0).toString();
            if (date.compareTo(start) >= 0 && date.compareTo(end) <= 0) {
                filtered.addRow(new String[]{
                        date,
                        model.getValueAt(i, 1).toString(),
                        model.getValueAt(i, 2).toString()});
            }
        }
        table.setModel(filtered);
    }

    private void showChart() {
        Map<String, Double> data = new HashMap<>();
        for (int i = 0; i < table.getRowCount(); i++) {
            String category = table.getValueAt(i, 1).toString();
            double amount = Double.parseDouble(table.getValueAt(i, 2).toString());
            data.put(category, data.getOrDefault(category, 0.0) + amount);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        for (String key : data.keySet()) {
            dataset.addValue(data.get(key), "Amount", key);
        }

        JFreeChart chart = ChartFactory.createBarChart(
                "Expense Analytics",
                "Category",
                "Amount",
                dataset
        );

        JFrame chartFrame = new JFrame("Budget Analytics");
        chartFrame.setSize(600, 400);
        chartFrame.add(new ChartPanel(chart));
        chartFrame.setVisible(true);
    }

    private JPanel labeledField(String label, JComponent field) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setForeground(Color.BLACK);
        l.setFont(new Font("SansSerif", Font.BOLD, 14));
        field.setFont(new Font("SansSerif", Font.PLAIN, 14));
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private void styleButton(JButton btn, Color color) {
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 14));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ModernExpenseTracker().setVisible(true));
    }

    class BackgroundPanel extends JPanel {
        private Image bg;
        public BackgroundPanel(String path) {
            try {
                bg = ImageIO.read(new File(path));
            } catch (IOException e) {
                System.out.println("Background not found");
            }
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (bg != null) {
                g.drawImage(bg, 0, 0, getWidth(), getHeight(), this);
            }
        }
    }
}
