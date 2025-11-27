package newjdbc1;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer; 
import java.awt.*;
import java.sql.*;
import java.util.Vector;
import java.util.concurrent.ExecutionException;

public class vamsiJDBC {

    // --- Aesthetic Constants ---
    private static final Color PRIMARY_COLOR = new Color(0, 150, 136); 
    private static final Font HEADER_FONT = new Font("Arial", Font.BOLD, 20);
    private static final Font BUTTON_FONT = new Font("Arial", Font.BOLD, 14);

    // --- Database Credentials (Verify these!) ---
    private static final String DB_URL = "jdbc:mysql://localhost:3306/vamsi";
    private static final String DB_USER = "nagavamsi";
    private static final String DB_PASS = "NagaVamsi@sql24"; 
    private static final String SQL_QUERY = "SELECT sr_no, car_com_name, model_name FROM cars"; 
    
    // --- Column Headers ---
    private static final String[] COLUMN_IDENTIFIERS = {"Sr. No", "Company Name", "Model Name"};

    public static void main(String[] args) {
        // Use the reliable Metal L&F
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.metal.MetalLookAndFeel");
        } catch (Exception e) {
            e.printStackTrace();
        }

        SwingUtilities.invokeLater(vamsiJDBC::createAndShowGUI);
    }

    private static void createAndShowGUI() {
        JFrame frame = new JFrame("Car Database Viewer - FINAL FIX");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(950, 650); 
        frame.setLocationRelativeTo(null);

        // --- 1. Header Label ---
        JLabel headerLabel = new JLabel("Car Database Interface", SwingConstants.CENTER);
        headerLabel.setFont(HEADER_FONT);
        headerLabel.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));

        // --- 2. Button ---
        JButton fetchButton = new JButton("Load Database Records");
        fetchButton.setFont(BUTTON_FONT);

        // --- 3. Status Label ---
        JLabel statusLabel = new JLabel("Application Ready. Click Load.", SwingConstants.CENTER);
        statusLabel.setFont(new Font("Arial", Font.ITALIC, 12));

        // --- 4. Table Setup ---
        DefaultTableModel model = new DefaultTableModel(COLUMN_IDENTIFIERS, 0); 
        JTable table = new JTable(model);
        JScrollPane scrollPane = new JScrollPane(table);

        // --- 5. Layout Setup ---
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonPanel.add(fetchButton);
        buttonPanel.add(statusLabel);
        
        frame.setLayout(new BorderLayout());
        frame.add(headerLabel, BorderLayout.NORTH);
        frame.add(scrollPane, BorderLayout.CENTER);
        frame.add(buttonPanel, BorderLayout.SOUTH);

        frame.setVisible(true); 
        
        // --- Action Listener ---
        fetchButton.addActionListener(e -> {
            fetchButton.setEnabled(false);
            // Pass the table instance to the worker so we can apply the renderer later
            new DataFetchWorker(frame, model, table, statusLabel, fetchButton).execute(); 
        });
    }
    
    /**
     * Creates and applies a DefaultTableCellRenderer to center all columns in the JTable.
     * @param table The JTable to modify.
     */
    private static void setCellRenderers(JTable table) {
        // Create a custom renderer instance
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        // Set the horizontal alignment property to CENTER
        centerRenderer.setHorizontalAlignment(JLabel.CENTER);
        
        // Apply the custom renderer to every column in the table
        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
        }
    }


    // --- SwingWorker Class (Modified to apply centering in done() method) ---
    static class DataFetchWorker extends SwingWorker<ResultSet, Void> {
        private final JFrame frame;
        private final DefaultTableModel tableModel;
        private final JTable table; // Added JTable instance
        private final JLabel statusLabel;
        private final JButton button;
        private String errorMessage = null;

        public DataFetchWorker(JFrame f, DefaultTableModel m, JTable t, JLabel l, JButton b) {
            this.frame = f;
            this.tableModel = m;
            this.table = t;
            this.statusLabel = l;
            this.button = b;
        }
        
        @Override
        protected ResultSet doInBackground() {
            try {
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setForeground(Color.ORANGE.darker());
                    statusLabel.setText("Loading data... Please wait.");
                });
                
                Class.forName("com.mysql.cj.jdbc.Driver"); 
                Connection con = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
                Statement st = con.createStatement();
                return st.executeQuery(SQL_QUERY);
            } catch (ClassNotFoundException e) {
                errorMessage = "Driver Error: MySQL JDBC Driver not found.";
                return null;
            } catch (SQLException ex) {
                errorMessage = "Database Connection Error: " + ex.getMessage();
                ex.printStackTrace();
                return null;
            }
        }

        @Override
        protected void done() {
            try {
                ResultSet rs = get();
                
                if (errorMessage != null) {
                    JOptionPane.showMessageDialog(frame, errorMessage, "CRITICAL ERROR", JOptionPane.ERROR_MESSAGE);
                    statusLabel.setText("FAILED: Check error message in console/popup.");
                    statusLabel.setForeground(Color.RED);
                } else if (rs != null) {
                    populateTableModel(rs, tableModel);
                    
                    // <<< CRITICAL FIX: Apply centering AFTER data and columns are loaded >>>
                    setCellRenderers(table); 
                    
                    statusLabel.setText("Data Loaded Successfully. Records: " + tableModel.getRowCount());
                    statusLabel.setForeground(new Color(0, 150, 0)); 
                    rs.getStatement().getConnection().close();
                } else {
                    statusLabel.setText("No data was retrieved (empty table).");
                    statusLabel.setForeground(Color.DARK_GRAY);
                }

            } catch (InterruptedException | ExecutionException | SQLException ex) {
                JOptionPane.showMessageDialog(frame, "Execution Error: " + ex.getMessage(), "Fatal Error", JOptionPane.ERROR_MESSAGE);
                statusLabel.setText("Fatal Error during processing.");
                statusLabel.setForeground(Color.RED);
            } finally {
                button.setEnabled(true);
            }
        }
        
        // --- Utility to convert ResultSet to TableModel ---
        private void populateTableModel(ResultSet rs, DefaultTableModel model) throws SQLException {
            model.setRowCount(0); 
            
            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();
            
            Vector<String> columnNames = new Vector<>();
            for (int i = 1; i <= columnCount; i++) {
                columnNames.add(metaData.getColumnLabel(i)); 
            }
            model.setColumnIdentifiers(columnNames);

            while (rs.next()) {
                Object[] rowData = new Object[columnCount];
                for (int i = 1; i <= columnCount; i++) {
                    rowData[i - 1] = rs.getObject(i);
                }
                model.addRow(rowData);
            }
        }
    }
}